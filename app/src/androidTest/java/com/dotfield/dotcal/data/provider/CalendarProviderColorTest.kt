package com.dotfield.dotcal.data.provider

import android.content.ContentProvider
import android.content.ContentResolver
import android.content.ContentValues
import android.content.ContentProviderOperation
import android.content.ContentProviderResult
import android.content.ContentUris
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.content.pm.ProviderInfo
import android.database.Cursor
import android.database.MatrixCursor
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.provider.CalendarContract
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dotfield.dotcal.data.DotCalRepository
import com.dotfield.dotcal.data.EventEditorData
import com.dotfield.dotcal.data.RecurringEditScope
import com.dotfield.dotcal.data.recurrenceOccurrenceId
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Exercises real Cursor/ContentValues mapping without touching any personal calendar. */
@RunWith(AndroidJUnit4::class)
class CalendarProviderColorTest {
    private lateinit var fake: ColorProvider
    private lateinit var source: CalendarProviderDataSource
    private lateinit var providerContext: Context

    @Before fun setup() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        fake = ColorProvider()
        fake.attachInfo(base, ProviderInfo().apply { authority = CalendarContract.AUTHORITY })
        val resolver = ContentResolver.wrap(fake)
        providerContext = object : ContextWrapper(base) {
            override fun getContentResolver() = resolver
            override fun getApplicationContext(): Context = this
            override fun checkPermission(permission: String, pid: Int, uid: Int) = PackageManager.PERMISSION_GRANTED
        }
        source = CalendarProviderDataSource(providerContext)
    }

    private fun event() = source.getEventsInRange(7L, 0L, Long.MAX_VALUE).single()

    @Test fun titleOnlySavePreservesRemoteColorChangedWhileEditorOpen() {
        val draft = event().copy(title = "Title only")
        fake.row[CalendarContract.Events.EVENT_COLOR_KEY] = "remote"
        fake.row[CalendarContract.Events.EVENT_COLOR] = 0xFFABCDEF.toInt()
        val saved = source.saveEvent(7, draft, emptyList(), writeColor = false)
        assertEquals("remote", fake.row[CalendarContract.Events.EVENT_COLOR_KEY])
        assertEquals("#ABCDEF", saved?.colorHex)
        assertTrue(fake.colorQueries.isEmpty())
    }

    @Test fun successfulInsertRetainsIdentityWhenReadBackFails() {
        val draft = event().copy(googleEventId = null)
        fake.acceptInserts = true
        fake.failEventReadAfterInsert = true
        val saved = source.saveEvent(7, draft, emptyList())!!
        assertEquals("13", saved.googleEventId)
        assertEquals(providerEventRoomId(7, "13"), saved.id)
        source.saveEvent(7, saved.copy(title = "Retry"), emptyList(), writeColor = false)
        assertEquals(1, fake.inserts)
    }

    @Test fun recurringInsertFailureLeavesMasterUntouched() {
        val master = event()
        val before = fake.row.toMap()
        assertTrue(runCatching {
            source.saveRecurringReplacement(7, master, master.copy(rrule = "FREQ=DAILY;COUNT=1"),
                7, master.copy(googleEventId = null), emptyList(), writeColor = false)
        }.isFailure)
        assertEquals(before, fake.row)
        assertTrue(fake.insertedRows.isEmpty())
    }

    @Test fun recurringMasterFailureRollsBackReplacement() {
        val master = event()
        val before = fake.row.toMap()
        fake.acceptInserts = true
        fake.rejectUpdates = true
        assertTrue(runCatching {
            source.saveRecurringReplacement(7, master, master.copy(rrule = "FREQ=DAILY;COUNT=1"),
                7, master.copy(googleEventId = null), emptyList(), writeColor = false)
        }.isFailure)
        assertEquals(before, fake.row)
        assertTrue(fake.insertedRows.isEmpty())
    }

    @Test fun recurringBatchPreservesRemoteDetailsAndCopiesCurrentColor() {
        fake.row[CalendarContract.Events.RRULE] = "FREQ=DAILY"
        val master = event()
        fake.row[CalendarContract.Events.TITLE] = "Remote title"
        fake.row[CalendarContract.Events.EVENT_COLOR_KEY] = "remote"
        fake.row[CalendarContract.Events.EVENT_COLOR] = 0xFFABCDEF.toInt()
        fake.acceptInserts = true
        val (savedMaster, savedReplacement) = source.saveRecurringReplacement(
            7, master, master.copy(rrule = "FREQ=DAILY;COUNT=1"), 7,
            master.copy(googleEventId = null, rrule = null, title = "Edited occurrence"), emptyList(), false,
        )
        assertEquals("Remote title", savedMaster.title)
        assertEquals("FREQ=DAILY;COUNT=1", savedMaster.rrule)
        assertEquals("remote", fake.insertedRows.single()[CalendarContract.Events.EVENT_COLOR_KEY])
        assertEquals("Edited occurrence", savedReplacement.title)
        assertEquals("13", savedReplacement.googleEventId)
    }

    @Test fun concurrentRecurrenceChangeRejectsBatchAndRollsBackInsert() {
        fake.row[CalendarContract.Events.RRULE] = "FREQ=DAILY"
        val master = event()
        fake.row[CalendarContract.Events.RRULE] = "FREQ=WEEKLY"
        fake.acceptInserts = true
        assertTrue(runCatching {
            source.saveRecurringReplacement(7, master, master.copy(rrule = "FREQ=DAILY;COUNT=1"),
                7, master.copy(googleEventId = null), emptyList(), false)
        }.isFailure)
        assertEquals("FREQ=WEEKLY", fake.row[CalendarContract.Events.RRULE])
        assertTrue(fake.insertedRows.isEmpty())
    }

    @Test fun calendarOnlyColorChangeRefreshesInheritedEvent() {
        val before = event()
        fake.calendarColor = 0xFF112233.toInt()
        val after = event()
        assertEquals("#112233", after.colorHex)
        assertNotEquals(before.syncVersion, after.syncVersion)
    }

    @Test fun unchangedInheritedColorDoesNotBecomeExplicitWhenTitleChanges() {
        val edited = event().copy(title = "Updated")
        source.saveEvent(7, edited, emptyList())
        assertNull(fake.row[CalendarContract.Events.EVENT_COLOR_KEY])
        assertNull(fake.row[CalendarContract.Events.EVENT_COLOR])
        assertEquals("Updated", fake.row[CalendarContract.Events.TITLE])
    }

    @Test fun selectedPaletteColorWritesKeyAndSurvivesReimport() {
        val saved = source.saveEvent(7, event().copy(colorHex = "#1234AB"), emptyList())
        assertEquals("blue", fake.row[CalendarContract.Events.EVENT_COLOR_KEY])
        assertEquals("#1234AB", saved?.colorHex)
        assertEquals("#1234AB", event().colorHex)
        assertTrue(fake.colorQueries.all { it.contentEquals(arrayOf("test-account", "com.google", "1")) })
    }

    @Test fun defaultClearsKeyAndFollowsFutureCalendarColor() {
        source.saveEvent(7, event().copy(colorHex = "#1234AB"), emptyList())
        source.saveEvent(7, event().copy(colorHex = null), emptyList())
        assertNull(fake.row[CalendarContract.Events.EVENT_COLOR_KEY])
        fake.calendarColor = 0xFF445566.toInt()
        assertEquals("#445566", event().colorHex)
    }

    @Test fun unsupportedColorDoesNotWriteOrInsert() {
        val before = fake.row.toMap()
        try {
            source.saveEvent(7, event().copy(colorHex = "#F0F0F0"), emptyList())
            fail("Unsupported color must be rejected")
        } catch (_: ProviderColorUnavailableException) { }
        assertEquals(before, fake.row)
        assertEquals(0, fake.inserts)
    }

    @Test fun failedUpdateDoesNotInsertDuplicate() {
        fake.rejectUpdates = true
        assertNull(source.saveEvent(7, event().copy(colorHex = "#1234AB"), emptyList()))
        assertEquals(0, fake.inserts)
    }

    @Test fun titleOnlySaveRejectsMovedOrDeletedProviderEvent() {
        val draft = event().copy(title = "Stale title")
        fake.row[CalendarContract.Events.CALENDAR_ID] = 8L
        assertNull(source.saveEvent(7, draft, emptyList(), writeColor = false))
        fake.row[CalendarContract.Events.CALENDAR_ID] = 7L
        fake.row[CalendarContract.Events.DELETED] = 1
        assertNull(source.saveEvent(7, draft, emptyList(), writeColor = false))
        assertEquals("Test", fake.row[CalendarContract.Events.TITLE])
        assertEquals(0, fake.inserts)
    }

    @Test fun bulkColorUndoPreservesLaterTitleAndRestoresInheritance() {
        val (_, undo) = source.changeEventColor(7, event().copy(colorHex = "#1234AB"))!!
        fake.row[CalendarContract.Events.TITLE] = "Later title"
        assertNotNull(source.undoEventColor(undo))
        assertEquals("Later title", fake.row[CalendarContract.Events.TITLE])
        assertNull(fake.row[CalendarContract.Events.EVENT_COLOR_KEY])
        assertNull(fake.row[CalendarContract.Events.EVENT_COLOR])
    }

    @Test fun bulkUndoRejectsLaterColorChange() {
        val (_, undo) = source.changeEventColor(7, event().copy(colorHex = "#1234AB"))!!
        fake.row[CalendarContract.Events.EVENT_COLOR_KEY] = "later"
        fake.row[CalendarContract.Events.EVENT_COLOR] = 0xFFABCDEF.toInt()
        assertNull(source.undoEventColor(undo))
        assertEquals("later", fake.row[CalendarContract.Events.EVENT_COLOR_KEY])
    }

    @Test fun bulkUndoRejectsDeletedEvent() {
        val (_, undo) = source.changeEventColor(7, event().copy(colorHex = "#1234AB"))!!
        fake.row[CalendarContract.Events.DELETED] = 1
        assertNull(source.undoEventColor(undo))
        assertEquals("blue", fake.row[CalendarContract.Events.EVENT_COLOR_KEY])
    }

    @Test fun bulkUndoRejectsMovedEvent() {
        val (_, undo) = source.changeEventColor(7, event().copy(colorHex = "#1234AB"))!!
        fake.row[CalendarContract.Events.CALENDAR_ID] = 8L
        assertNull(source.undoEventColor(undo))
        assertEquals("blue", fake.row[CalendarContract.Events.EVENT_COLOR_KEY])
    }

    @Test fun bulkDefaultUndoRestoresPreexistingUnkeyedColor() {
        fake.row[CalendarContract.Events.EVENT_COLOR] = 0xFFABCDEF.toInt()
        val (_, undo) = source.changeEventColor(7, event().copy(colorHex = null))!!
        assertNull(fake.row[CalendarContract.Events.EVENT_COLOR])
        assertNotNull(source.undoEventColor(undo))
        assertNull(fake.row[CalendarContract.Events.EVENT_COLOR_KEY])
        assertEquals(0xFFABCDEF.toInt(), fake.row[CalendarContract.Events.EVENT_COLOR])
    }

    @Test fun unchangedBulkColorDoesNotOfferUndo() {
        assertNull(source.changeEventColor(7, event()))
    }

    @Test fun concurrentColorChangeAfterWriteDoesNotBecomeOurUndoSnapshot() {
        fake.afterNextUpdate = {
            fake.row[CalendarContract.Events.EVENT_COLOR_KEY] = "later"
            fake.row[CalendarContract.Events.EVENT_COLOR] = 0xFFABCDEF.toInt()
        }
        assertNull(source.changeEventColor(7, event().copy(colorHex = "#1234AB")))
        assertEquals("later", fake.row[CalendarContract.Events.EVENT_COLOR_KEY])
    }

    @Test fun newEventCanInheritCalendarColorWithoutPaletteLookup() {
        source.validateEventColor(7, event().copy(googleEventId = null, googleCalendarId = null))
        assertTrue(fake.colorQueries.isEmpty())
    }

    @Test fun unsupportedRecurringReplacementColorLeavesOriginalSeriesUntouched() = kotlinx.coroutines.runBlocking {
        assertRecurringFailurePreservesOriginal("#F0F0F0", expectColorFailure = true)
    }

    @Test fun lateRecurringProviderFailureLeavesRoomAndMasterUntouched() = kotlinx.coroutines.runBlocking {
        fake.acceptInserts = true
        fake.rejectUpdates = true
        assertRecurringFailurePreservesOriginal("#778899", expectColorFailure = false)
    }

    private suspend fun assertRecurringFailurePreservesOriginal(color: String, expectColorFailure: Boolean) {
        for (scope in listOf(RecurringEditScope.ThisEvent, RecurringEditScope.ThisAndFollowing)) {
            val database = androidx.room.Room.inMemoryDatabaseBuilder(providerContext, com.dotfield.dotcal.data.DotCalDatabase::class.java).build()
            try {
                fake.row[CalendarContract.Events.RRULE] = "FREQ=DAILY"
                val master = event()
                val dao = database.calendarDao()
                dao.upsertAccountPreservingEvents(com.dotfield.dotcal.data.CalendarAccount(
                    id = master.accountId, accountName = "test", displayName = "test", accountType = "GOOGLE",
                    color = "#778899", isVisible = 1, isPrimary = 0, sortOrder = 0,
                ))
                dao.upsertEvent(master)
                val occurrenceStart = master.startTimeMs + 86_400_000L
                val date = java.time.Instant.ofEpochMilli(occurrenceStart).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                val before = fake.row.toMap()
                try {
                    DotCalRepository(dao, providerContext).saveLocalEvent(
                        master.copy(id = recurrenceOccurrenceId(master.id, occurrenceStart)),
                        EventEditorData(
                            accountId = master.accountId, title = "Updated", description = "", location = "",
                            date = date, endDate = date, startTime = java.time.LocalTime.of(9, 0),
                            endTime = java.time.LocalTime.of(10, 0), isAllDay = false, reminderMinutes = null,
                            rrule = master.rrule, imageUris = "[]", voiceNotePath = null, colorHex = color,
                        ),
                        scope,
                    )
                    fail("Rejected recurring edit must leave the original series intact")
                } catch (failure: Exception) {
                    if (expectColorFailure) assertTrue(failure is ProviderColorUnavailableException)
                    else assertTrue(failure is android.content.OperationApplicationException)
                }
                assertEquals(before, fake.row)
                assertEquals(master, dao.getEvent(master.id))
                if (expectColorFailure) assertEquals(0, fake.inserts)
                assertTrue(fake.insertedRows.isEmpty())
            } finally {
                database.close()
            }
        }
    }

    @Test fun roomColorUpdatePreservesDetailsAndRejectsStaleColor() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = androidx.room.Room.inMemoryDatabaseBuilder(context, com.dotfield.dotcal.data.DotCalDatabase::class.java).build()
        try {
            val dao = database.calendarDao()
            val original = event()
            dao.upsertAccountPreservingEvents(com.dotfield.dotcal.data.CalendarAccount(
                id = original.accountId, accountName = "test", displayName = "test", accountType = "GOOGLE",
                color = "#778899", isVisible = 1, isPrimary = 0, sortOrder = 0,
            ))
            dao.upsertEvent(original.copy(title = "Later edit"))
            assertEquals(1, dao.updateColorIfCurrent(original.id, original.colorHex, "#1234AB", 1L))
            assertEquals("Later edit", dao.getEvent(original.id)?.title)
            assertEquals(0, dao.updateColorIfCurrent(original.id, original.colorHex, "#FFFFFF", 2L))
            assertEquals("#1234AB", dao.getEvent(original.id)?.colorHex)
            assertEquals(1, dao.updateColorIfCurrent(original.id, "#1234AB", null, 3L))
            assertEquals(1, dao.updateColorIfCurrent(original.id, null, "#445566", 4L))
        } finally {
            database.close()
        }
    }

    private class ColorProvider : ContentProvider() {
        var calendarColor = 0xFF778899.toInt()
        var rejectUpdates = false
        var inserts = 0
        var acceptInserts = false
        var failEventReadAfterInsert = false
        val insertedRows = mutableListOf<MutableMap<String, Any?>>()
        var afterNextUpdate: (() -> Unit)? = null
        val colorQueries = mutableListOf<Array<out String>>()
        val row = mutableMapOf<String, Any?>(
            CalendarContract.Events._ID to 12L,
            CalendarContract.Events.CALENDAR_ID to 7L,
            CalendarContract.Events.TITLE to "Test",
            CalendarContract.Events.DTSTART to 1_800_000_000_000L,
            CalendarContract.Events.DTEND to 1_800_003_600_000L,
            CalendarContract.Events.EVENT_TIMEZONE to "UTC",
            CalendarContract.Events.ALL_DAY to 0,
            CalendarContract.Events.DELETED to 0,
            CalendarContract.Events.EVENT_COLOR_KEY to null,
            CalendarContract.Events.EVENT_COLOR to null,
        )
        override fun onCreate() = true
        override fun getType(uri: Uri): String? = null
        override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor {
            val columns = projection ?: emptyArray()
            val cursor = MatrixCursor(columns)
            when (uri.pathSegments.first()) {
                "calendars" -> cursor.addRow(columns.map { column ->
                    when (column) {
                        CalendarContract.Calendars.CALENDAR_COLOR -> calendarColor
                        CalendarContract.Calendars.ACCOUNT_NAME -> "test-account"
                        CalendarContract.Calendars.ACCOUNT_TYPE -> "com.google"
                        else -> 7L
                    }
                })
                "colors" -> {
                    colorQueries += selectionArgs ?: emptyArray()
                    cursor.addRow(columns.map { if (it == CalendarContract.Colors.COLOR_KEY) "blue" else 0xFF1234AB.toInt() })
                }
                "events" -> {
                    if (failEventReadAfterInsert && insertedRows.isNotEmpty()) error("Injected read failure")
                    (listOf(row) + insertedRows).forEach { candidate ->
                        if (matchesEvent(uri, selection, selectionArgs, candidate)) cursor.addRow(columns.map { candidate[it] })
                    }
                }
            }
            return cursor
        }
        override fun insert(uri: Uri, values: ContentValues?): Uri? {
            if (uri.pathSegments.first() != "events") return ContentUris.withAppendedId(uri, 1)
            inserts++
            if (!acceptInserts) return null
            val id = 13L + insertedRows.size
            insertedRows += values!!.valueSet().associate { it.key to it.value }.toMutableMap().apply {
                put(CalendarContract.Events._ID, id)
                put(CalendarContract.Events.DELETED, 0)
            }
            return ContentUris.withAppendedId(uri, id)
        }

        override fun applyBatch(operations: ArrayList<ContentProviderOperation>): Array<ContentProviderResult> {
            val original = row.toMap()
            val inserted = insertedRows.map { it.toMutableMap() }
            return try {
                super.applyBatch(operations)
            } catch (failure: Exception) {
                row.clear(); row.putAll(original)
                insertedRows.clear(); insertedRows.addAll(inserted)
                throw failure
            }
        }
        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
        override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int {
            if (rejectUpdates) return 0
            val target = (listOf(row) + insertedRows).firstOrNull { matchesEvent(uri, selection, selectionArgs, it) } ?: return 0
            values!!.valueSet().forEach { target[it.key] = it.value }
            if (values.getAsString(CalendarContract.Events.EVENT_COLOR_KEY) == "blue") {
                target[CalendarContract.Events.EVENT_COLOR] = 0xFF1234AB.toInt()
            }
            afterNextUpdate?.also { afterNextUpdate = null }?.invoke()
            return 1
        }

        // Evaluate the caller's SQL independently, including null binds and calendar/deleted guards.
        private fun matchesEvent(uri: Uri, selection: String?, args: Array<out String>?, row: Map<String, Any?> = this.row): Boolean {
            if (uri.pathSegments.size > 1 && uri.lastPathSegment != row[CalendarContract.Events._ID].toString()) return false
            return SQLiteDatabase.create(null).use { database ->
                database.execSQL("CREATE TABLE events (_id INTEGER, calendar_id INTEGER, deleted INTEGER, dtstart INTEGER, eventColor_index TEXT, eventColor INTEGER, rrule TEXT, exdate TEXT)")
                val values = ContentValues().apply {
                    listOf("_id", "calendar_id", "deleted", "dtstart", "eventColor_index", "eventColor", "rrule", "exdate").forEach { column ->
                        val value = row[column]
                        if (value == null) putNull(column) else put(column, value.toString())
                    }
                }
                database.insertOrThrow("events", null, values)
                database.query("events", arrayOf("_id"), selection, args, null, null, null).use { it.moveToFirst() }
            }
        }
    }
}
