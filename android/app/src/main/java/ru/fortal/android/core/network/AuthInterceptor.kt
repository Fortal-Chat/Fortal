package ru.fortal.android.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import ru.fortal.android.domain.security.TokenStorage
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthInterceptor @Inject constructor(
    private val tokenStorage: TokenStorage
): Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        val path = originalRequest.url.encodedPath

        val isPublicEndpoint =
            path.endsWith("/auth/login") ||
                    path.endsWith("/auth/register") ||
                    path.endsWith("/health")

        if (isPublicEndpoint) {
            return chain.proceed(originalRequest)
        }

        val token = runBlocking(Dispatchers.IO) {
            tokenStorage.getToken()
        }

        val authenticatedRequest = if (!token.isNullOrBlank()) {
            originalRequest.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            originalRequest
        }

        return chain.proceed(authenticatedRequest)
    }
}