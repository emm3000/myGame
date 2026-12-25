package com.emm.mygame.core.network.platform

import java.net.HttpURLConnection
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response

internal class BearerInterceptor(
    private val tokenStore: TokenStore,
    private val onUnreadable: () -> Unit,
    private val onRefused: (refusedToken: String) -> Unit,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response = when (val stored: StoredToken = tokenStore.stored()) {
        StoredToken.Absent -> chain.proceed(chain.request())
        StoredToken.Unreadable -> {
            onUnreadable()
            chain.proceed(chain.request())
        }
        is StoredToken.Held -> proceedWith(stored.token, chain)
    }

    private fun proceedWith(token: String, chain: Interceptor.Chain): Response {
        val request: Request = chain.request().newBuilder().header("Authorization", "Bearer $token").build()
        val response: Response = chain.proceed(request)
        if (response.code == HttpURLConnection.HTTP_UNAUTHORIZED) onRefused(token)
        return response
    }
}
