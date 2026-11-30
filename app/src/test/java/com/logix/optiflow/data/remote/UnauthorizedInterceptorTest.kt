package com.logix.optiflow.data.remote

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class UnauthorizedInterceptorTest {
    private val backend = ApiTestServer()
    private val events = SessionEvents()

    @Before
    fun setUp() = backend.start()

    @After
    fun tearDown() {
        backend.shutdown()
        AuthTokenHolder.token = null
    }

    private fun call(code: Int, withToken: Boolean) {
        backend.respond(code = code, body = "{}")
        val client = OkHttpClient.Builder().addInterceptor(UnauthorizedInterceptor(events)).build()
        val request = Request.Builder().url(backend.server.url("/api/v1/patients"))
        if (withToken) request.header("Authorization", "Bearer token")
        client.newCall(request.build()).execute().close()
    }

    @Test
    fun `a 401 with a token closes the session`() = runTest {
        var expired = 0
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { events.expired.collect { expired++ } }
        AuthTokenHolder.token = "token"

        call(401, withToken = true)

        assertEquals(1, expired)
        assertNull(AuthTokenHolder.token)
    }

    @Test
    fun `a 401 without a token is a failed sign in, not an expired session`() = runTest {
        var expired = 0
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { events.expired.collect { expired++ } }

        call(401, withToken = false)

        assertEquals(0, expired)
    }

    @Test
    fun `other responses keep the session`() = runTest {
        var expired = 0
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { events.expired.collect { expired++ } }
        AuthTokenHolder.token = "token"

        call(403, withToken = true)

        assertEquals(0, expired)
        assertEquals("token", AuthTokenHolder.token)
    }
}
