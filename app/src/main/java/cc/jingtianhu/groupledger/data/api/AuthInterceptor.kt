package cc.jingtianhu.groupledger.data.api

import cc.jingtianhu.groupledger.data.repository.PrefsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

class AuthInterceptor @Inject constructor(
    private val prefsRepository: PrefsRepository
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val requestBuilder = request.newBuilder()

        // Don't add auth header for login/register endpoints
        val url = request.url.toString()
        val isAuthEndpoint = url.contains("/api/register/") || url.contains("/api/login/")
        
        if (!isAuthEndpoint) {
            // Get token and add to header if it exists
            val token = runBlocking { prefsRepository.getToken().first() }
            token?.let {
                requestBuilder.addHeader("Authorization", "Token $it")
            }
        }

        return chain.proceed(requestBuilder.build())
    }
}
