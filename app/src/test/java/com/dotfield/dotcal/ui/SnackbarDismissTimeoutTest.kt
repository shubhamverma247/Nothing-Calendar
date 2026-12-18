package com.dotfield.dotcal.ui

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SnackbarDismissTimeoutTest {
    @Test
    fun timeoutDismissesSnackbarAndReturnsItsResult() = runBlocking {
        val shown = CompletableDeferred<String>()
        var dismissed = false

        val result = withDismissTimeout(
            timeoutMillis = 20,
            show = { shown.await() },
            dismiss = {
                dismissed = true
                shown.complete("dismissed")
            },
        )

        assertTrue(dismissed)
        assertEquals("dismissed", result)
    }
}
