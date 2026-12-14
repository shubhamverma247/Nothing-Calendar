package com.dotfield.dotcal.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dotfield.dotcal.data.sidestore.SharedSideStore
import com.dotfield.dotcal.data.smartviews.SmartView
import com.dotfield.dotcal.data.smartviews.SmartViewDateRange
import com.dotfield.dotcal.data.smartviews.SmartViewTaskStatus
import com.dotfield.dotcal.data.smartviews.SmartViewType
import com.dotfield.dotcal.data.smartviews.SmartViewMatcher
import com.dotfield.dotcal.data.tasks.TaskOccurrenceCompletion
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.DayOfWeek
import java.time.ZoneId
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class DotCalRepositoryRecurringTaskCompletionTest {
    private lateinit var database: DotCalDatabase
    private lateinit var repository: DotCalRepository
    private lateinit var dao: CalendarDao
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, DotCalDatabase::class.java).build()
        dao = database.calendarDao()
        repository = DotCalRepository(dao, context)
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun completingOccurrenceLeavesFutureOccurrenceOpen() = runBlocking {
        val zoneId = ZoneId.systemDefault()
        val start = LocalDate.now().atTime(9, 0).atZone(zoneId).toInstant().toEpochMilli()
        val master = task(UUID.randomUUID().toString(), start, zoneId)
        dao.insertAccountIfAbsent(account)
        dao.upsertEvent(master)
        val today = master.copy(id = recurrenceOccurrenceId(master.id, start))

        repository.setTaskCompleted(today, completed = true)

        assertEquals(0, dao.getEvent(master.id)?.isCompleted)
        val occurrences = repository.observeTasks().first().filter { it.baseEventId() == master.id }.take(2)
        assertEquals(listOf(1, 0), occurrences.map { it.isCompleted })
    }

    @Test
    fun removingRecurrenceThroughTaskEditorPrunesOccurrenceCompletions() = runBlocking {
        val zoneId = ZoneId.systemDefault()
        val date = LocalDate.now()
        val start = date.atTime(9, 0).atZone(zoneId).toInstant().toEpochMilli()
        val master = task(UUID.randomUUID().toString(), start, zoneId)
        val occurrence = master.copy(id = recurrenceOccurrenceId(master.id, start))
        val sideStore = SharedSideStore(context)
        dao.insertAccountIfAbsent(account)
        dao.upsertEvent(master)
        repository.setTaskCompleted(occurrence, completed = true)

        repository.saveLocalTask(
            existing = master,
            data = TaskEditorData(
                title = master.title,
                date = date,
                time = java.time.LocalTime.of(9, 0),
                reminderMinutes = null,
                rrule = null,
            ),
        )

        assertEquals(null, sideStore.read(TaskOccurrenceCompletion.Namespace, occurrence.id))
    }

    @Test
    fun backupRestoresRecurringOccurrenceCompletion() = runBlocking {
        val zoneId = ZoneId.systemDefault()
        val start = LocalDate.now().atTime(9, 0).atZone(zoneId).toInstant().toEpochMilli()
        val master = task(UUID.randomUUID().toString(), start, zoneId)
        val occurrence = master.copy(id = recurrenceOccurrenceId(master.id, start))
        val sideStore = SharedSideStore(context)
        dao.insertAccountIfAbsent(account)
        dao.upsertEvent(master)
        repository.setTaskCompleted(occurrence, completed = true)

        val backup = repository.exportBackup()
        sideStore.remove(TaskOccurrenceCompletion.Namespace, occurrence.id)
        repository.importBackup(backup)

        val restored = repository.observeTasks().first().first { it.id == occurrence.id }
        assertEquals(1, restored.isCompleted)
        sideStore.remove(TaskOccurrenceCompletion.Namespace, occurrence.id)
    }

    @Test
    fun completedSmartViewUsesRecurringOccurrenceStatus() = runBlocking {
        val zoneId = ZoneId.systemDefault()
        val start = LocalDate.now().atTime(9, 0).atZone(zoneId).toInstant().toEpochMilli()
        val master = task(UUID.randomUUID().toString(), start, zoneId)
        val occurrence = master.copy(id = recurrenceOccurrenceId(master.id, start))
        dao.insertAccountIfAbsent(account)
        dao.upsertEvent(master)
        repository.setTaskCompleted(occurrence, completed = true)

        val view = SmartView(
            id = "completed-this-week",
            name = "Completed this week",
            query = "Daily task",
            type = SmartViewType.Tasks,
            taskStatus = SmartViewTaskStatus.Completed,
            dateRange = SmartViewDateRange.ThisWeek,
            createdAtMs = 1L,
        )
        val candidates = repository.searchItems(view)
        val results = SmartViewMatcher.filter(candidates, view, LocalDate.now(), DayOfWeek.MONDAY)

        assertEquals(listOf(occurrence.id), results.map { it.id })
        SharedSideStore(context).remove(TaskOccurrenceCompletion.Namespace, occurrence.id)
    }

    @Test
    fun deletingAndRestoringSeriesRoundTripsOccurrenceCompletionMarkers() = runBlocking {
        val zoneId = ZoneId.systemDefault()
        val start = LocalDate.now().atTime(9, 0).atZone(zoneId).toInstant().toEpochMilli()
        val master = task(UUID.randomUUID().toString(), start, zoneId)
        val occurrence = master.copy(id = recurrenceOccurrenceId(master.id, start))
        val sideStore = SharedSideStore(context)
        dao.insertAccountIfAbsent(account)
        dao.upsertEvent(master)
        repository.setTaskCompleted(occurrence, completed = true)
        val completedAt = sideStore.read(TaskOccurrenceCompletion.Namespace, occurrence.id)

        repository.deleteLocalEvent(master)

        assertEquals(null, sideStore.read(TaskOccurrenceCompletion.Namespace, occurrence.id))
        assertEquals(true, repository.restoreDeleted(master.id))
        assertEquals(completedAt, sideStore.read(TaskOccurrenceCompletion.Namespace, occurrence.id))
        sideStore.remove(TaskOccurrenceCompletion.Namespace, occurrence.id)
    }

    @Test
    fun excludingOccurrenceRemovesItsCompletionMarker() = runBlocking {
        val zoneId = ZoneId.systemDefault()
        val start = LocalDate.now().atTime(9, 0).atZone(zoneId).toInstant().toEpochMilli()
        val master = task(UUID.randomUUID().toString(), start, zoneId)
        val occurrence = master.copy(id = recurrenceOccurrenceId(master.id, start))
        val sideStore = SharedSideStore(context)
        dao.insertAccountIfAbsent(account)
        dao.upsertEvent(master)
        repository.setTaskCompleted(occurrence, completed = true)

        repository.deleteLocalEvent(occurrence, RecurringEditScope.ThisEvent)

        assertEquals(null, sideStore.read(TaskOccurrenceCompletion.Namespace, occurrence.id))
    }

    @Test
    fun widgetTaskQueryKeepsOverdueOpenTasksAndBoundsCompletedHistory() = runBlocking {
        val zoneId = ZoneId.systemDefault()
        val todayStart = LocalDate.now().atStartOfDay(zoneId).toInstant().toEpochMilli()
        val oldStart = todayStart - 7 * 86_400_000L
        val oldOpen = task(UUID.randomUUID().toString(), oldStart, zoneId).copy(rrule = null)
        val oldCompleted = task(UUID.randomUUID().toString(), oldStart, zoneId).copy(
            rrule = null,
            isCompleted = 1,
            completedAtMs = oldStart,
        )
        dao.insertAccountIfAbsent(account)
        dao.upsertEvent(oldOpen)
        dao.upsertEvent(oldCompleted)

        val tasks = dao.getTasksForWidget(
            rangeStartMs = todayStart,
            rangeEndMs = todayStart + 7 * 86_400_000L,
            accountId = null,
        )

        assertEquals(listOf(oldOpen.id), tasks.map { it.id })
    }

    private fun task(id: String, start: Long, zoneId: ZoneId) = CalendarEvent(
        id = id,
        accountId = account.id,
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
        completedAtMs = null,
        voiceNotePath = null,
        createdAtMs = start,
        updatedAtMs = start,
    )

    private val account = CalendarAccount(
        id = DotCalRepository.LOCAL_ACCOUNT_ID,
        accountName = "Local",
        displayName = "Local",
        accountType = "LOCAL",
        color = "#FF3B30",
        isVisible = 1,
        isPrimary = 1,
        sortOrder = 0,
    )
}
