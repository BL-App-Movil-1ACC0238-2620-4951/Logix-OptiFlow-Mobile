package com.logix.optiflow.data.remote

import com.logix.optiflow.di.NetworkModule
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

/** Backend simulado con MockWebServer y el mismo Moshi que usa la app. */
class ApiTestServer {
    val server = MockWebServer()
    val moshi = NetworkModule.provideMoshi()

    fun start() = server.start()

    fun shutdown() = server.shutdown()

    fun respond(code: Int = 200, body: String = "") {
        server.enqueue(MockResponse().setResponseCode(code).setBody(body).addHeader("Content-Type", "application/json"))
    }

    fun <T> api(type: Class<T>, client: OkHttpClient = OkHttpClient()): T =
        Retrofit.Builder()
            .baseUrl(server.url("/api/v1/"))
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(type)
}
