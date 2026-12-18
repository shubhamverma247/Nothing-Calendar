package com.dotfield.dotcal.reminders

import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class ReminderAlarmSchedulingTest {
    @Test
    fun concurrentAlarmLimitUsesFallbackInsteadOfPropagating() {
        var fallbackCalled = false
        var alarmCancelled = false
        var attempts = 0

        val scheduled = runAlarmScheduleWithFallback(
            scheduleAlarm = {
                attempts++
                throw IllegalStateException("maximum alarms reached")
            },
            cancelExistingAlarm = { alarmCancelled = true },
            scheduleFallback = { fallbackCalled = true },
        )

        assertFalse(scheduled)
        assertEquals(2, attempts)
        assertTrue(alarmCancelled)
        assertTrue(fallbackCalled)
    }

    @Test
    fun successfulAlarmDoesNotScheduleFallback() {
        var fallbackCalled = false

        val scheduled = runAlarmScheduleWithFallback(
            scheduleAlarm = {},
            cancelExistingAlarm = { fail("A successful alarm should not be cancelled") },
            scheduleFallback = { fallbackCalled = true },
        )

        assertTrue(scheduled)
        assertFalse(fallbackCalled)
    }

    @Test
    fun replacingAtAlarmLimitCancelsOldAlarmAndRetries() {
        var attempts = 0
        var fallbackCalled = false

        val scheduled = runAlarmScheduleWithFallback(
            scheduleAlarm = {
                attempts++
                if (attempts == 1) throw IllegalStateException("maximum alarms reached")
            },
            cancelExistingAlarm = {},
            scheduleFallback = { fallbackCalled = true },
        )

        assertTrue(scheduled)
        assertEquals(2, attempts)
        assertFalse(fallbackCalled)
    }

    @Test
    fun unrelatedSchedulingFailuresStillPropagate() {
        try {
            runAlarmScheduleWithFallback(
                scheduleAlarm = { throw SecurityException("permission denied") },
                cancelExistingAlarm = { fail("Unrelated exception must not cancel the alarm") },
                scheduleFallback = { fail("Fallback must only handle the alarm quota exception") },
            )
            fail("SecurityException should propagate")
        } catch (error: SecurityException) {
            assertEquals("permission denied", error.message)
        }
    }
}
