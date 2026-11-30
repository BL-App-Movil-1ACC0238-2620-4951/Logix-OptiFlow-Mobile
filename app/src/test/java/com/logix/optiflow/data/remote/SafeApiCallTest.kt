package com.logix.optiflow.data.remote

import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SafeApiCallTest {
    @Test
    fun `returns the value of a successful call`() = runTest {
        assertEquals(Result.success(42), safeApiCall { 42 })
    }

    @Test
    fun `returns the error as a failure instead of throwing`() = runTest {
        val result = safeApiCall<Int> { throw IOException("offline") }
        assertTrue(result.exceptionOrNull() is IOException)
    }

    @Test(expected = CancellationException::class)
    fun `does not swallow a cancellation`() = runTest {
        safeApiCall<Int> { throw CancellationException("cancelled") }
    }
}
