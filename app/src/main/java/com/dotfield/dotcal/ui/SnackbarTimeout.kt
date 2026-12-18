package com.dotfield.dotcal.ui

import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal suspend fun <T> withDismissTimeout(
    timeoutMillis: Long,
    show: suspend () -> T,
    dismiss: () -> Unit,
): T = coroutineScope {
    val dismissJob = launch {
        delay(timeoutMillis)
        dismiss()
    }
    try {
        show()
    } finally {
        dismissJob.cancel()
    }
}
