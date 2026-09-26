package com.carborator.app.core.common

import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ResultTest {

    @Test
    fun asResult_success_emitsLoadingThenSuccess() = runTest {
        val result = flowOf("test_data")
            .asResult()
            .toList()

        assertEquals(2, result.size)
        assertTrue(result[0] is Result.Loading)
        assertEquals(Result.Success("test_data"), result[1])
    }

    @Test
    fun asResult_error_emitsLoadingThenError() = runTest {
        val exception = RuntimeException("Test error")
        val result = flow<String> { throw exception }
            .asResult()
            .toList()

        assertEquals(2, result.size)
        assertTrue(result[0] is Result.Loading)
        assertTrue(result[1] is Result.Error)
        assertEquals("Test error", (result[1] as Result.Error).exception.message)
    }
}
