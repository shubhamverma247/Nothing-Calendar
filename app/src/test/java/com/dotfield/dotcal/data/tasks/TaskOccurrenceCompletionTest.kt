package com.dotfield.dotcal.data.tasks

import com.dotfield.dotcal.data.CalendarEvent
import com.dotfield.dotcal.data.recurrenceOccurrenceId
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class TaskOccurrenceCompletionTest {
    @Test
    fun `completed occurrence markers materialize for all-time search`() {
        val master = CalendarEvent(
            id = "daily",
            accountId = "local",
            title = "Daily task",
            startTimeMs = 1_000L,
            endTimeMs = 2_000L,
            timeZone = "UTC",
            isAllDay = 0,
            colorHex = null,
            rrule = "FREQ=DAILY",
            source = "LOCAL",
            googleEventId = null,
            googleCalendarId = null,
            isTask = 1,
            completedAtMs = null,
            voiceNotePath = null,
            createdAtMs = 1_000L,
            updatedAtMs = 1_000L,
        )
        val occurrenceId = recurrenceOccurrenceId(master.id, 5_000L)

        val result = completedRecurringTaskOccurrences(
            listOf(master),
            mapOf(occurrenceId to "6000"),
        )

        assertEquals(listOf(occurrenceId), result.map { it.id })
        assertEquals(5_000L, result.single().startTimeMs)
        assertEquals(1, result.single().isCompleted)
        assertEquals(6_000L, result.single().completedAtMs)
    }
    private val zoneId = ZoneId.of("UTC")

    @Test
    fun `completion marker affects only matching recurrence occurrence`() {
        val first = occurrence(LocalDate.of(2026, 12, 9))
        val second = occurrence(LocalDate.of(2026, 12, 10))
        val completedAt = first.startTimeMs + 1_000L

        val result = applyTaskOccurrenceCompletions(
            listOf(first, second),
            mapOf(first.id to completedAt.toString()),
        )

        assertEquals(listOf(1, 0), result.map { it.isCompleted })
        assertEquals(completedAt, result.first().completedAtMs)
        assertEquals(null, result.last().completedAtMs)
    }

    @Test
    fun `legacy series completion maps to completion day only`() {
        val completedAt = LocalDate.of(2026, 12, 9).atTime(18, 0).atZone(zoneId).toInstant().toEpochMilli()
        val first = occurrence(LocalDate.of(2026, 12, 9), masterCompletedAt = completedAt)
        val second = occurrence(LocalDate.of(2026, 12, 10), masterCompletedAt = completedAt)

        val result = applyTaskOccurrenceCompletions(listOf(first, second), emptyMap())

        assertEquals(listOf(1, 0), result.map { it.isCompleted })
    }

    @Test
    fun `standalone task keeps master completion`() {
        val task = occurrence(LocalDate.of(2026, 12, 9)).copy(id = "task", rrule = null, isCompleted = 1)

        assertEquals(1, applyTaskOccurrenceCompletions(listOf(task), emptyMap()).single().isCompleted)
    }

    @Test
    fun `invalid and excluded recurrence markers are selected for pruning`() {
        val first = LocalDate.of(2026, 12, 9).atTime(9, 0).atZone(zoneId).toInstant().toEpochMilli()
        val second = LocalDate.of(2026, 12, 10).atTime(9, 0).atZone(zoneId).toInstant().toEpochMilli()
        val third = LocalDate.of(2026, 12, 11).atTime(9, 0).atZone(zoneId).toInstant().toEpochMilli()
        val task = occurrence(LocalDate.of(2026, 12, 9)).copy(
            id = "daily-task",
            rrule = "FREQ=DAILY;COUNT=3",
            exceptionDates = "[$second]",
        )
        val firstId = recurrenceOccurrenceId(task.id, first)
        val secondId = recurrenceOccurrenceId(task.id, second)
        val thirdId = recurrenceOccurrenceId(task.id, third)
        val unrelatedId = recurrenceOccurrenceId("other-task", second)
        val completions = mapOf(
            firstId to "1",
            secondId to "2",
            thirdId to "3",
            unrelatedId to "4",
        )

        assertEquals(
            setOf(secondId),
            taskOccurrenceCompletionKeysToRemove(task, completions),
        )
    }

    @Test
    fun `non recurring task selects all old occurrence markers for pruning`() {
        val task = occurrence(LocalDate.of(2026, 12, 9)).copy(id = "daily-task", rrule = null)
        val occurrenceId = recurrenceOccurrenceId(task.id, task.startTimeMs)

        assertEquals(
            setOf(occurrenceId),
            taskOccurrenceCompletionKeysToRemove(task, mapOf(occurrenceId to "1")),
        )
    }

    private fun occurrence(date: LocalDate, masterCompletedAt: Long? = null): CalendarEvent {
        val start = date.atTime(9, 0).atZone(zoneId).toInstant().toEpochMilli()
        return CalendarEvent(
            id = recurrenceOccurrenceId("daily-task", start),
            accountId = "local",
            title = "Daily task",
            startTimeMs = start,
            endTimeMs = start + 3_600_000L,
            timeZone = zoneId.id,
            isAllDay = 0,
            colorHex = null,
            rrule = "FREQ=DAILY",
            source = "LOCAL",
            googleEventId = null,
            googleCalendarId = null,
            isTask = 1,
            isCompleted = if (masterCompletedAt == null) 0 else 1,
            completedAtMs = masterCompletedAt,
            voiceNotePath = null,
            createdAtMs = start,
            updatedAtMs = start,
        )
    }
}
