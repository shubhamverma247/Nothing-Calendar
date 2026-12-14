package com.dotfield.dotcal.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dotfield.dotcal.data.shifts.ShiftPattern
import com.dotfield.dotcal.data.shifts.ShiftPatternStore
import com.dotfield.dotcal.data.shifts.ShiftType
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DotCalRepositoryShiftCancellationTest {
    private lateinit var database: DotCalDatabase
    private lateinit var repository: DotCalRepository
    private lateinit var dao: CalendarDao
    private lateinit var context: Context
    private lateinit var store: ShiftPatternStore
    private val patternId = UUID.randomUUID().toString()
    private val typeId = UUID.randomUUID().toString()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, DotCalDatabase::class.java).build()
        dao = database.calendarDao()
        repository = DotCalRepository(dao, context)
        store = ShiftPatternStore(context)
    }

    @After
    fun tearDown() {
        store.removeGenerationsForPattern(patternId)
        store.removePattern(patternId)
        store.removeType(typeId)
        database.close()
    }

    @Test
    fun cancelledShiftStaysSuppressedDuringRegenerationAndUndoRestoresIt() = runBlocking {
        val date = LocalDate.now().plusDays(1)
        val type = ShiftType(
            id = typeId,
            name = "Day shift",
            colorHex = "#FF3B30",
            startMinuteOfDay = 9 * 60,
            durationMinutes = 8 * 60,
            isAllDay = false,
            reminderMinutes = null,
            createdAtMs = 1L,
        )
        val pattern = ShiftPattern(
            id = patternId,
            name = "Rotation",
            cycleShiftTypeIds = listOf(typeId),
            cycleStartDate = date,
            createdAtMs = 1L,
        )
        repository.saveShiftType(type)
        repository.saveShiftPattern(pattern)
        val generation = repository.previewShiftPattern(patternId, date, date, accountId = null)
        assertEquals(1, repository.applyShiftPattern(generation).createdCount)
        val generatedEvent = dao.getAllUserEventsForExport().single { it.title == type.name }

        val cancellation = repository.previewShiftCancellation(patternId, date, date)
        val result = repository.applyShiftCancellation(cancellation)

        assertEquals(1, result.removedCount)
        assertNull(dao.getEvent(generatedEvent.id))
        assertEquals(true, store.listGenerations().single().events.single().cancelled)

        val regeneration = repository.previewShiftPattern(patternId, date, date, accountId = null)
        val regenerationResult = repository.applyShiftPattern(regeneration)
        assertEquals(0, regenerationResult.createdCount)
        assertNull(dao.getEvent(generatedEvent.id))

        repository.undoBulkEdit(requireNotNull(result.undoToken))

        assertEquals(generatedEvent, dao.getEvent(generatedEvent.id))
        assertFalse(store.listGenerations().single().events.single().cancelled)
    }
}
