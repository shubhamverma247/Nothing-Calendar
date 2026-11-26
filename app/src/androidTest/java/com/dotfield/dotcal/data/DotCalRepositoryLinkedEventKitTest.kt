package com.dotfield.dotcal.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dotfield.dotcal.data.kits.LinkedEventKitPlanner
import com.dotfield.dotcal.data.kits.LinkedEventKitTemplates
import com.dotfield.dotcal.reminders.EventReminderScheduler
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DotCalRepositoryLinkedEventKitTest {
    private lateinit var database: DotCalDatabase
    private lateinit var repository: DotCalRepository
    private lateinit var dao: CalendarDao

    @Before
    fun setUp() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, DotCalDatabase::class.java).build()
        dao = database.calendarDao()
        repository = DotCalRepository(dao, context, FakeEventReminderScheduler())
        repository.setIsPro(true)
    }

    @After
    fun tearDown() = runBlocking {
        repository.setIsPro(false)
        database.close()
    }

    @Test
    fun confirmedKitCreatesThreeLocalItemsAndUndoRemovesThem() = runBlocking {
        val preview = LinkedEventKitPlanner.preview(
            LinkedEventKitTemplates.meeting,
            "Product review",
            Instant.parse("2026-12-10T09:00:00Z").toEpochMilli(),
        )!!

        val token = repository.applyLinkedEventKit(preview).getOrThrow()
        val created = token.appliedEvents.mapNotNull { dao.getEvent(it.id) }

        assertEquals(3, created.size)
        assertTrue(created.all { it.source == "LOCAL" && it.accountId == DotCalRepository.LOCAL_ACCOUNT_ID })
        assertEquals(listOf(1, 0, 1), created.sortedBy { it.startTimeMs }.map { it.isTask })
        assertTrue(repository.undoLinkedEventKit(token))
        assertTrue(created.all { dao.getEvent(it.id) == null })
    }

    @Test
    fun undoRefusesToDeleteKitAfterMemberChanges() = runBlocking {
        val preview = LinkedEventKitPlanner.preview(
            LinkedEventKitTemplates.travel,
            "Delhi trip",
            Instant.parse("2026-12-10T09:00:00Z").toEpochMilli(),
        )!!
        val token = repository.applyLinkedEventKit(preview).getOrThrow()
        val anchor = token.appliedEvents.single { it.isTask == 0 }
        dao.upsertEvent(anchor.copy(title = "Changed after apply", updatedAtMs = anchor.updatedAtMs + 1))

        assertFalse(repository.undoLinkedEventKit(token))
        assertTrue(token.appliedEvents.all { dao.getEvent(it.id) != null })
    }

    @Test
    fun freeEntitlementCannotApplyKit() = runBlocking {
        repository.setIsPro(false)
        val preview = LinkedEventKitPlanner.preview(LinkedEventKitTemplates.deadline, "Launch", 10_000_000L)!!

        assertTrue(repository.applyLinkedEventKit(preview).isFailure)
        assertTrue(preview.items.all { dao.getEvent(it.id) == null })
    }

    @Test
    fun existingEventIdRejectsWholeKitWithoutOverwrite() = runBlocking {
        val preview = LinkedEventKitPlanner.preview(LinkedEventKitTemplates.meeting, "Review", 10_000_000L)!!
        val item = preview.items.first()
        val existing = CalendarEvent(
            id = item.id,
            accountId = DotCalRepository.LOCAL_ACCOUNT_ID,
            title = "Keep me",
            startTimeMs = 1_000L,
            endTimeMs = 2_000L,
            timeZone = "UTC",
            isAllDay = 0,
            colorHex = null,
            rrule = null,
            source = "LOCAL",
            googleEventId = null,
            googleCalendarId = null,
            completedAtMs = null,
            voiceNotePath = null,
            createdAtMs = 1L,
            updatedAtMs = 1L,
        )
        repository.ensureLocalAccount()
        dao.upsertEvent(existing)

        assertTrue(repository.applyLinkedEventKit(preview).isFailure)
        assertEquals(existing, dao.getEvent(existing.id))
        assertTrue(preview.items.drop(1).all { dao.getEvent(it.id) == null })
    }

    @Test
    fun anchorMoveUpdatesWholeKitAtomicallyAndGuardedUndoRestoresIt() = runBlocking {
        val preview = LinkedEventKitPlanner.preview(
            LinkedEventKitTemplates.meeting,
            "Product review",
            Instant.parse("2026-12-10T09:00:00Z").toEpochMilli(),
        )!!
        val created = repository.applyLinkedEventKit(preview).getOrThrow().appliedEvents
        val anchor = created.single { it.isTask == 0 }
        val move = repository.previewLinkedEventKitMove(
            anchor,
            EventEditorData(
                title = anchor.title, description = "", location = "",
                date = LocalDate.of(2026, 12, 12), endDate = LocalDate.of(2026, 12, 12),
                startTime = LocalTime.of(13, 30), endTime = LocalTime.of(14, 30),
                isAllDay = false, reminderMinutes = null, rrule = null,
            ),
        )!!

        val token = repository.applyLinkedEventKitMove(move, EventEditorData(
            title = anchor.title, description = "", location = "",
            date = LocalDate.of(2026, 12, 12), endDate = LocalDate.of(2026, 12, 12),
            startTime = LocalTime.of(13, 30), endTime = LocalTime.of(14, 30),
            isAllDay = false, reminderMinutes = null, rrule = null,
        )).getOrThrow()

        assertEquals(3, token.appliedEvents.count { dao.getEvent(it.id) == it })
        assertTrue(repository.undoLinkedEventKitMove(token))
        assertEquals(3, created.count { dao.getEvent(it.id) == it })
    }

    @Test
    fun concurrentMemberChangeRejectsLinkedMoveWithoutPartialWrite() = runBlocking {
        val preview = LinkedEventKitPlanner.preview(LinkedEventKitTemplates.travel, "Trip", 1_800_000_000_000L)!!
        val created = repository.applyLinkedEventKit(preview).getOrThrow().appliedEvents
        val anchor = created.single { it.isTask == 0 }
        val data = EventEditorData(
            title = anchor.title, description = "", location = "",
            date = LocalDate.of(2027, 1, 17), endDate = LocalDate.of(2027, 1, 17),
            startTime = LocalTime.NOON, endTime = LocalTime.of(16, 0),
            isAllDay = false, reminderMinutes = null, rrule = null,
        )
        val move = repository.previewLinkedEventKitMove(anchor, data)!!
        val member = created.first { it.isTask == 1 }
        val changed = member.copy(title = "Changed concurrently", updatedAtMs = member.updatedAtMs + 1)
        dao.upsertEvent(changed)

        assertTrue(repository.applyLinkedEventKitMove(move, data).isFailure)
        assertEquals(changed, dao.getEvent(member.id))
        assertEquals(anchor, dao.getEvent(anchor.id))
    }
}

private class FakeEventReminderScheduler : EventReminderScheduler {
    override fun scheduleReminder(reminder: EventReminder, event: CalendarEvent, occurrenceStartTimeMs: Long) = Unit
    override fun cancelReminder(alarmRequestCode: Int) = Unit
    override fun scheduleSnooze(
        eventId: String,
        eventTitle: String,
        alarmRequestCode: Int,
        triggerAtMs: Long,
        snoozeMinutes: Int,
        isTask: Boolean,
    ) = Unit
}
