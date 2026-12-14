package com.dotfield.dotcal.widget

import com.dotfield.dotcal.data.CalendarEvent
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetTaskSelectionTest {
    @Test
    fun `completed tasks are hidden unless configured`() {
        val open = task("open", completed = false)
        val completed = task("completed", completed = true)

        assertEquals(listOf("open"), selectWidgetTasks(listOf(open, completed), showCompleted = false).map { it.id })
        assertEquals(listOf("open", "completed"), selectWidgetTasks(listOf(open, completed), showCompleted = true).map { it.id })
    }

    @Test
    fun `recently completed tasks sort before older completions`() {
        val old = task("old", completed = true, startTimeMs = 1L, completedAtMs = 10L)
        val recent = task("recent", completed = true, startTimeMs = 1L, completedAtMs = 20L)

        assertEquals(
            listOf("recent", "old"),
            selectWidgetTasks(listOf(old, recent), showCompleted = true).map { it.id },
        )
    }

    @Test
    fun `completing a visible task keeps its chronological widget position`() {
        val first = task("first", completed = true, startTimeMs = 1L, completedAtMs = 100L)
        val second = task("second", completed = false, startTimeMs = 2L)
        val third = task("third", completed = false, startTimeMs = 3L)
        val fourth = task("fourth", completed = false, startTimeMs = 4L)

        assertEquals(
            listOf("first", "second", "third", "fourth"),
            selectWidgetTasks(listOf(first, second, third, fourth), showCompleted = true).map { it.id },
        )
    }

    private fun task(
        id: String,
        completed: Boolean,
        startTimeMs: Long = 1L,
        completedAtMs: Long? = if (completed) 2L else null,
    ) = CalendarEvent(
        id = id,
        accountId = "local",
        title = id,
        startTimeMs = startTimeMs,
        endTimeMs = startTimeMs + 1L,
        timeZone = "UTC",
        isAllDay = 0,
        colorHex = null,
        rrule = null,
        source = "LOCAL",
        googleEventId = null,
        googleCalendarId = null,
        isTask = 1,
        isCompleted = if (completed) 1 else 0,
        completedAtMs = completedAtMs,
        voiceNotePath = null,
        createdAtMs = 1L,
        updatedAtMs = 1L,
    )
}
