package com.dotfield.dotcal.reminders

import android.content.Intent
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/** Delivers a reminder through its normal receiver when AlarmManager has reached its app quota. */
class ReminderAlarmFallbackWorker(
    appContext: Context,
    workerParameters: WorkerParameters,
) : CoroutineWorker(appContext, workerParameters) {
    override suspend fun doWork(): Result {
        val action = inputData.getString(KEY_ACTION) ?: return Result.failure()
        val requestCode = inputData.getInt(ReminderReceiver.EXTRA_ALARM_REQUEST_CODE, Int.MIN_VALUE)
        if (requestCode == Int.MIN_VALUE) return Result.failure()

        val intent = Intent(applicationContext, ReminderReceiver::class.java).setAction(action)
        inputData.keyValueMap.forEach { (key, value) ->
            when (value) {
                is String -> intent.putExtra(key, value)
                is Boolean -> intent.putExtra(key, value)
                is Int -> intent.putExtra(key, value)
                is Long -> intent.putExtra(key, value)
            }
        }
        applicationContext.sendBroadcast(intent)
        return Result.success()
    }

    companion object {
        internal const val KEY_ACTION = "reminder_fallback_action"
    }
}

internal fun runAlarmScheduleWithFallback(
    scheduleAlarm: () -> Unit,
    cancelExistingAlarm: () -> Unit,
    scheduleFallback: () -> Unit,
): Boolean {
    try {
        scheduleAlarm()
        return true
    } catch (_: IllegalStateException) {
        cancelExistingAlarm()
    }
    return try {
        scheduleAlarm()
        true
    } catch (_: IllegalStateException) {
        scheduleFallback()
        false
    }
}
