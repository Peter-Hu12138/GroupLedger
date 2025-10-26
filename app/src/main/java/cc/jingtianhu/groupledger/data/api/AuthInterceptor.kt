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
        val requestBuilder = chain.request().newBuilder()

        // Get token and add to header if it exists
        val token = runBlocking { prefsRepository.getToken().first() }
        token?.let {
            requestBuilder.addHeader("Authorization", "Token $it")
        }

        return chain.proceed(requestBuilder.build())
    }
}
