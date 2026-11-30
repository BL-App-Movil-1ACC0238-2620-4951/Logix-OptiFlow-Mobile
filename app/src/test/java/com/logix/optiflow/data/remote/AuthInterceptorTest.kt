package com.logix.optiflow.data.remote

import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class AuthInterceptorTest {
    private val backend = ApiTestServer()

    @Before
    fun setUp() = backend.start()

    @After
    fun tearDown() = backend.shutdown()

    private fun call(token: String?) {
        backend.respond(body = "{}")
        val client = OkHttpClient.Builder().addInterceptor(AuthInterceptor { token }).build()
        client.newCall(Request.Builder().url(backend.server.url("/api/v1/patients")).build()).execute().close()
    }

    @Test
    fun `sends the bearer token when there is a session`() {
        call("abc.def.ghi")
        assertEquals("Bearer abc.def.ghi", backend.server.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun `does not send authorization without a session`() {
        call(null)
        assertNull(backend.server.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun `does not send authorization with a blank token`() {
        call("  ")
        assertNull(backend.server.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun `sends english as the default language`() {
        call(null)
        assertEquals("en-US", backend.server.takeRequest().getHeader("Accept-Language"))
    }
}
