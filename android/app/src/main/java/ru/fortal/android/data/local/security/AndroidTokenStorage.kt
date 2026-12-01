package ru.fortal.android.data.local.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import ru.fortal.android.domain.security.TokenStorage
import java.nio.charset.StandardCharsets
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject

//Создаем файл настроек
//В этом файле будет лежать сам токен, но уже в зашифрованном виде
private val Context.secureTokenDataStore by preferencesDataStore(
    name = "secure_token"
)

class AndroidTokenStorage @Inject constructor(
    @ApplicationContext private val context: Context
): TokenStorage {
    private val tokenKey = stringPreferencesKey(
        "encrypted_access_token"
    )

    override suspend fun saveToken(token: String) {
        require(token.isNotBlank()) {
            "Token must not be blank"
        }

        val encryptedToken = encrypt(token)

        context.secureTokenDataStore.edit { preferences ->
            preferences[tokenKey] = encryptedToken
        }
    }

    override suspend fun getToken(): String? {
        val encryptedToken = context.secureTokenDataStore
            .data
            .first()[tokenKey]
            ?: return null

        return try {
            decrypt(encryptedToken)
        } catch (e: GeneralSecurityException) {
            clearToken()
            null
        } catch (_: IllegalArgumentException) {
            clearToken()
            null
        }
    }

    override suspend fun clearToken() {
        context.secureTokenDataStore.edit { preferences ->
            preferences.remove(tokenKey)
        }
    }

    private fun encrypt(value: String): String {
        //создаем шифратор и переводим в режим шифрования с нашим ключом
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.ENCRYPT_MODE,
            getOrCreateSecurityKey()
        )

        //Текст токена переводится в байты и шифруется
        val encryptedBytes = cipher.doFinal(
            value.toByteArray(StandardCharsets.UTF_8)
        )

        //cipher.iv - Вектор инициализации
        //случайный набор из 12 байт, который система генерирует при каждом шифровании
        //В начало зашифрованных байтов приклеивается iv
        //без него потом не получится расшифровать данные
        val payload = cipher.iv + encryptedBytes

        //Набор байтов превращается в обычную строку из букв и цифр без переносов строк
        // чтобы её можно было спокойно записать в DataStore
        return Base64.encodeToString(
            payload,
            Base64.NO_WRAP
        )
    }

    private fun decrypt(value: String): String {
        //Строка из Base64 превращается обратно в массив байтов
        val payload = Base64.decode(
            value,
            Base64.NO_WRAP
        )
        //Проверяется, что длина массива больше 12 байт
        // иначе там нет iv, данные сломаны
        if (payload.size <= IV_LENGTH_BYTES + TAG_LENGTH_BYTES) {
            throw GeneralSecurityException(
                "Invalid encrypted token"
            )
        }

        //Массив разрезается на две части
        //первые 12 байт — это iv, всё остальное — зашифрованный токен
        val iv = payload.copyOfRange(
            0,
            IV_LENGTH_BYTES
        )
        val encryptedBytes = payload.copyOfRange(
            IV_LENGTH_BYTES,
            payload.size
        )

        //Шифратор запускается в режиме расшифровки
        //ему передается секретный ключ из Keystore, извлеченный iv и длина проверочного тега
        //проверочный тег - число которое гарантирует что зашифрованные данные никто не изменил
        val cipher = Cipher.getInstance(TRANSFORMATION)

        val securityKey = getExistingSecurityKey()
            ?: throw GeneralSecurityException(
                "Encryption key is missing"
            )

        cipher.init(
            Cipher.DECRYPT_MODE,
            securityKey,
            GCMParameterSpec(TAG_LENGTH_BITS, iv)
        )

        //Байты расшифровываются и превращаются обратно в исходную строку токена
        return String(
            cipher.doFinal(encryptedBytes),
            StandardCharsets.UTF_8
        )
    }

    //Создает или берет существующий ключ, чтобы шифровать токены
    private fun getOrCreateSecurityKey(): SecretKey {

        //Защита от многопоточности
        //Если два потока одновременно попросят ключ, один подождет, пока другой закончит
        //Чтобы не создавать два ключа
        synchronized(KEY_LOCK) {

            //подключаемся к специальному защищенному хранилищу
            val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE)
            keyStore.load(null)

            //берем ключ если уже есть
            val existingKey = keyStore.getKey(
                KEY_ALIAS,
                null
            ) as? SecretKey

            if(existingKey != null){
                return existingKey
            }

            //Если ключа еще нет, то ко готовим кей генератор по стандарту шифрования AES
            val keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                ANDROID_KEY_STORE
            )

            //Задаем правила безопасности ключа
            val keySpec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            ) //ключ нужен и для шифрования, и для расшифровки
                .setKeySize(256)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM) //современный режим шифрования
                .setEncryptionPaddings(
                    KeyProperties.ENCRYPTION_PADDING_NONE
                ) //отключаем добавление пустых байтов в конец данных
                //заставляем систему каждый раз использовать
                //новый вектор инициализации
                .setRandomizedEncryptionRequired(true)
                .build()

            keyGenerator.init(keySpec)

            return keyGenerator.generateKey()
        }
    }

    private fun getExistingSecurityKey(): SecretKey? {
        synchronized(KEY_LOCK) {
            val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE)
            keyStore.load(null)

            return keyStore.getKey(
                KEY_ALIAS,
                null
            ) as? SecretKey
        }
    }


    private companion object {
        const val KEY_ALIAS = "fortal_access_token_key"

        const val ANDROID_KEY_STORE = "AndroidKeyStore"

        const val TRANSFORMATION = "AES/GCM/NoPadding"

        const val IV_LENGTH_BYTES = 12

        const val TAG_LENGTH_BITS = 128

        const val TAG_LENGTH_BYTES = TAG_LENGTH_BITS / 8

        val KEY_LOCK = Any()
    }
}