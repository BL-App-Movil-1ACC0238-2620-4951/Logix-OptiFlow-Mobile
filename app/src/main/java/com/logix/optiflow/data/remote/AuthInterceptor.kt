package com.logix.optiflow.data.remote

import com.logix.optiflow.i18n.AppText
import okhttp3.Interceptor
import okhttp3.Response

/** Agrega el idioma elegido y `Authorization: Bearer <token>` cuando hay una sesión iniciada. */
class AuthInterceptor(
    private val tokenProvider: () -> String?,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = tokenProvider()
        val builder = chain.request().newBuilder().header("Accept-Language", AppText.languageTag)
        if (!token.isNullOrBlank()) builder.header("Authorization", "Bearer $token")
        return chain.proceed(builder.build())
    }
}
