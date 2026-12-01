package ru.fortal.android.data.local.security

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.security.KeyStore

@RunWith(AndroidJUnit4::class)
class AndroidTokenStorageTest {

    private val context
        get() = InstrumentationRegistry
            .getInstrumentation()
            .targetContext

    private lateinit var storage: AndroidTokenStorage

    @Before
    fun setUp() = runBlocking {
        storage = AndroidTokenStorage(context)
        storage.clearToken()
    }

    @After
    fun tearDown() = runBlocking {
        storage.clearToken()
    }

    @Test
    fun saveToken_canBeRetrieved() = runBlocking {
        storage.saveToken("test-jwt-token")

        assertEquals(
            "test-jwt-token",
            storage.getToken()
        )
    }

    @Test
    fun clearToken_removesStoredToken() = runBlocking {
        storage.saveToken("test-jwt-token")

        storage.clearToken()

        assertNull(storage.getToken())
    }

    @Test
    fun savingNewToken_replacesPreviousToken() = runBlocking {
        storage.saveToken("old-jwt-token")
        storage.saveToken("new-jwt-token")

        assertEquals(
            "new-jwt-token",
            storage.getToken()
        )
    }

    @Test
    fun newStorageInstance_canReadPreviouslySavedToken() = runBlocking {
        storage.saveToken("persistent-jwt-token")

        val anotherStorage = AndroidTokenStorage(context)

        assertEquals(
            "persistent-jwt-token",
            anotherStorage.getToken()
        )
    }

    @Test
    fun getToken_returnsNullWhenNothingSaved() = runBlocking {
        assertNull(storage.getToken())
    }


    @Test
    fun missingKeystoreKey_clearsTokenWithoutCreatingNewKey() = runBlocking {
        storage.saveToken("test-jwt-token")

        val keyStore = KeyStore.getInstance("AndroidKeyStore")
        keyStore.load(null)

        keyStore.deleteEntry("fortal_access_token_key")

        assertNull(storage.getToken())

        // Проверяем, что чтение не создало новый ключ.
        keyStore.load(null)

        assertFalse(
            keyStore.containsAlias("fortal_access_token_key")
        )
    }

}
