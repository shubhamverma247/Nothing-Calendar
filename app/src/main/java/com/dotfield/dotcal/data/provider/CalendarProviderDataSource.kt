package com.dotfield.dotcal.data.provider

import com.dotfield.dotcal.NOTHING_RED_HEX
import android.Manifest
import android.content.ContentUris
import android.content.ContentResolver
import android.content.ContentProviderOperation
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.dotfield.dotcal.data.CALENDAR_ACCESS_READ
import com.dotfield.dotcal.data.CalendarAccount
import com.dotfield.dotcal.data.CalendarEvent
import kotlin.math.absoluteValue
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.TimeZone

internal fun providerCalendarSelection(): String {
    return "${CalendarContract.Calendars.VISIBLE} != 0 OR ${CalendarContract.Calendars.SYNC_EVENTS} != 0"
}

internal fun providerCalendarAccessLevel(rawAccessLevel: Int?): Int {
    return rawAccessLevel ?: CALENDAR_ACCESS_READ
}

class CalendarProviderDataSource(private val context: Context) {
    private val contentResolver: ContentResolver = context.contentResolver

    fun hasCalendarReadPermission(): Boolean {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
    }

    fun hasCalendarWritePermission(): Boolean {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED
    }

    fun getDeviceCalendars(): List<CalendarAccount> {
        if (!hasCalendarReadPermission()) return emptyList()
        val cursor = runCatching {
            contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                CALENDAR_PROJECTION,
                providerCalendarSelection(),
                null,
                "${CalendarContract.Calendars.CALENDAR_DISPLAY_NAME} ASC",
            )
        }.getOrNull() ?: return emptyList()
        return cursor.use { calendars ->
            buildList {
                while (calendars.moveToNext()) {
                    val calendarId = calendars.getLong(CALENDAR_ID_INDEX)
                    val accountType = calendars.getStringOrNull(CALENDAR_ACCOUNT_TYPE_INDEX).orEmpty()
                    val providerType = if (accountType.contains("google", ignoreCase = true)) "GOOGLE" else "DEVICE"
                    add(
                        CalendarAccount(
                            id = providerAccountId(calendarId),
                            accountName = calendars.getStringOrNull(CALENDAR_ACCOUNT_NAME_INDEX).orEmpty(),
                            displayName = calendars.getStringOrNull(CALENDAR_DISPLAY_NAME_INDEX).takeUnless { it.isNullOrBlank() }
                                ?: calendars.getStringOrNull(CALENDAR_ACCOUNT_NAME_INDEX).takeUnless { it.isNullOrBlank() }
                                ?: "Calendar",
                            accountType = providerType,
                            color = calendars.getColorHex(CALENDAR_COLOR_INDEX),
                            isVisible = calendars.getIntOrDefault(CALENDAR_VISIBLE_INDEX, 1),
                            isPrimary = 0,
                            sortOrder = calendars.position + PROVIDER_SORT_OFFSET,
                            accessLevel = providerCalendarAccessLevel(calendars.getIntOrNull(CALENDAR_ACCESS_LEVEL_INDEX)),
                        ),
                    )
                }
            }
        }
    }

    fun getEventsInRange(calendarId: Long, startMs: Long, endMs: Long): List<CalendarEvent> {
        if (!hasCalendarReadPermission()) return emptyList()
        val calendarColor = getCalendarColor(calendarId)
        val cursor = runCatching {
            contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                EVENT_PROJECTION,
                "${CalendarContract.Events.CALENDAR_ID} = ? AND ${CalendarContract.Events.DELETED} = 0 AND ${CalendarContract.Events.DTSTART} < ?",
                arrayOf(calendarId.toString(), endMs.toString()),
                "${CalendarContract.Events.DTSTART} ASC",
            )
        }.getOrNull() ?: return emptyList()
        return cursor.use { events ->
            val providerEventIds = buildList {
                while (events.moveToNext()) {
                    add(events.getLong(EVENT_ID_INDEX).toString())
                }
            }
            val reminderMinutesByEventId = getReminderMinutesForEvents(providerEventIds)
            val attendeesByEventId = getAttendeesForEvents(providerEventIds)
            events.moveToPosition(-1)
            buildList {
                while (events.moveToNext()) {
                    val providerEventId = events.getLong(EVENT_ID_INDEX).toString()
                    events.toCalendarEvent(
                        calendarId = calendarId,
                        calendarColor = calendarColor,
                        rangeStartMs = startMs,
                        rangeEndMs = endMs,
                        reminderMinutes = reminderMinutesByEventId[providerEventId].orEmpty(),
                        attendees = attendeesByEventId[providerEventId].orEmpty(),
                    )?.let(::add)
                }
            }
        }
    }

    fun saveEvent(calendarId: Long, event: CalendarEvent, reminderMinutes: List<Int>, writeColor: Boolean = true): CalendarEvent? {
        if (!hasCalendarWritePermission()) return null
        // Validate before any write; an unsupported color must not trigger insert fallback.
        val colorValues = if (writeColor) eventColorValues(calendarId, event) else ContentValues()
        val existingProviderId = event.googleEventId?.toLongOrNull()
        val savedProviderId = if (existingProviderId == null) {
            insertEvent(calendarId, event, colorValues)
        } else {
            // A failed update is not proof that the event was deleted. Never duplicate it.
            updateEvent(existingProviderId, calendarId, event, colorValues).takeIf { it }?.let { existingProviderId }
        } ?: return null
        replaceReminders(savedProviderId, reminderMinutes)
        return readAcknowledgedEvent(calendarId, savedProviderId, event)
    }

    // The write has committed. Read-back is best effort, not evidence that insert failed.
    private fun readAcknowledgedEvent(calendarId: Long, eventId: Long, draft: CalendarEvent): CalendarEvent =
        try {
            getEvent(calendarId, eventId.toString())
        } catch (_: Exception) {
            null
        } ?: draft.copy(
            id = providerEventRoomId(calendarId, eventId.toString()),
            accountId = providerAccountId(calendarId), source = "GOOGLE",
            googleEventId = eventId.toString(), googleCalendarId = calendarId.toString(), syncVersion = 0,
        )

    /** No sequential fallback: a rejected batch must not truncate the original series. */
    fun saveRecurringReplacement(
        calendarId: Long,
        original: CalendarEvent,
        updated: CalendarEvent,
        replacementCalendarId: Long,
        replacement: CalendarEvent,
        reminderMinutes: List<Int>,
        writeColor: Boolean,
    ): Pair<CalendarEvent, CalendarEvent> {
        check(hasCalendarWritePermission()) { "Calendar write permission required" }
        val originalId = requireNotNull(original.googleEventId?.toLongOrNull())
        val colors = if (!writeColor && calendarId == replacementCalendarId) {
            val current = checkNotNull(readColorSnapshot(calendarId, originalId))
            ContentValues().apply {
                put(CalendarContract.Events.EVENT_COLOR_KEY, current.key)
                if (current.key.isNullOrEmpty()) {
                    current.color?.let { put(CalendarContract.Events.EVENT_COLOR, it) }
                        ?: putNull(CalendarContract.Events.EVENT_COLOR)
                }
            }
        } else eventColorValues(replacementCalendarId, replacement)
        val minutes = reminderMinutes.normalizedProviderReminderMinutes()
        val operations = arrayListOf(
            ContentProviderOperation.newInsert(CalendarContract.Events.CONTENT_URI)
                .withValues(eventValues(replacementCalendarId, replacement, true).apply {
                    putAll(colors)
                    put(CalendarContract.Events.HAS_ALARM, if (minutes.isEmpty()) 0 else 1)
                }).build(),
        )
        minutes.forEach { minute ->
            operations += ContentProviderOperation.newInsert(CalendarContract.Reminders.CONTENT_URI)
                .withValueBackReference(CalendarContract.Reminders.EVENT_ID, 0)
                .withValue(CalendarContract.Reminders.MINUTES, minute)
                .withValue(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT).build()
        }
        operations += recurrenceUpdateOperation(calendarId, original, updated)
        val results = contentResolver.applyBatch(CalendarContract.AUTHORITY, operations)
        val replacementId = ContentUris.parseId(checkNotNull(results.first().uri))
        return readAcknowledgedEvent(calendarId, originalId, updated) to
            readAcknowledgedEvent(replacementCalendarId, replacementId, replacement)
    }

    fun updateRecurringMaster(calendarId: Long, original: CalendarEvent, updated: CalendarEvent): CalendarEvent {
        check(hasCalendarWritePermission()) { "Calendar write permission required" }
        contentResolver.applyBatch(CalendarContract.AUTHORITY, arrayListOf(recurrenceUpdateOperation(calendarId, original, updated)))
        return readAcknowledgedEvent(calendarId, requireNotNull(original.googleEventId?.toLongOrNull()), updated)
    }

    private fun recurrenceUpdateOperation(calendarId: Long, original: CalendarEvent, updated: CalendarEvent): ContentProviderOperation {
        // Only recurrence fields change on the original. Guard against a stale/moved/deleted master.
        val predicates = mutableListOf("calendar_id = ?", "deleted = 0")
        val args = mutableListOf(calendarId.toString())
        fun guard(column: String, value: String?) {
            if (value == null) predicates += "$column IS NULL"
            else { predicates += "$column IS ?"; args += value }
        }
        guard(CalendarContract.Events.RRULE, original.rrule)
        guard(CalendarContract.Events.EXDATE, providerExdateFromExceptionDates(original.exceptionDates, original.isAllDay, original.timeZone))
        val recurrence = ContentValues().apply {
            put(CalendarContract.Events.RRULE, updated.rrule)
            put(CalendarContract.Events.EXDATE, providerExdateFromExceptionDates(updated.exceptionDates, updated.isAllDay, updated.timeZone))
        }
        guard(CalendarContract.Events.DTSTART, eventValues(calendarId, original, false).getAsString(CalendarContract.Events.DTSTART))
        return ContentProviderOperation.newUpdate(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, requireNotNull(original.googleEventId?.toLongOrNull())))
            .withValues(recurrence).withSelection(predicates.joinToString(" AND "), args.toTypedArray())
            .withExpectedCount(1).build()
    }

    /**
     * Cancel one occurrence without updating the recurring master event. Provider-backed
     * calendars need an exception row so Google/Outlook sync does not interpret EXDATE as a
     * series rewrite.
     */
    fun cancelEventOccurrence(
        googleEventId: String,
        occurrenceStartMs: Long,
        occurrenceEndMs: Long,
        isAllDay: Int,
        timeZone: String,
    ): Boolean {
        if (!hasCalendarWritePermission()) return false
        val providerEventId = googleEventId.toLongOrNull() ?: return false
        val exceptionUri = ContentUris.withAppendedId(
            CalendarContract.Events.CONTENT_EXCEPTION_URI,
            providerEventId,
        )
        val providerStartMs = providerCanceledOccurrenceTime(occurrenceStartMs, isAllDay, timeZone)
        val providerTimeZone = providerEventTimeZone(isAllDay, timeZone)
        val values = ContentValues().apply {
            put(CalendarContract.Events.ORIGINAL_INSTANCE_TIME, providerStartMs)
            put(CalendarContract.Events.DTSTART, providerStartMs)
            put(CalendarContract.Events.DURATION, providerCanceledOccurrenceDuration(occurrenceStartMs, occurrenceEndMs, isAllDay))
            put(CalendarContract.Events.STATUS, CalendarContract.Events.STATUS_CANCELED)
            put(CalendarContract.Events.ALL_DAY, isAllDay)
            put(CalendarContract.Events.EVENT_TIMEZONE, providerTimeZone)
        }
        return runCatching { contentResolver.insert(exceptionUri, values) != null }.getOrDefault(false)
    }

    fun deleteEvent(googleEventId: String): Boolean {
        if (!hasCalendarWritePermission()) return false
        val providerEventId = googleEventId.toLongOrNull() ?: return false
        val eventUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, providerEventId)
        return runCatching { contentResolver.delete(eventUri, null, null) > 0 }.getOrDefault(false)
    }

    private fun insertEvent(calendarId: Long, event: CalendarEvent, colorValues: ContentValues): Long? {
        val uri = runCatching {
            contentResolver.insert(CalendarContract.Events.CONTENT_URI, eventValues(calendarId, event, includeCalendarId = true).apply { putAll(colorValues) })
        }.getOrNull() ?: return null
        return ContentUris.parseId(uri).takeIf { it >= 0L }
    }

    private fun updateEvent(providerEventId: Long, calendarId: Long, event: CalendarEvent, colorValues: ContentValues): Boolean {
        val eventUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, providerEventId)
        return runCatching {
            contentResolver.update(
                eventUri, eventValues(calendarId, event, includeCalendarId = false).apply { putAll(colorValues) },
                "${CalendarContract.Events.CALENDAR_ID} = ? AND ${CalendarContract.Events.DELETED} = 0", arrayOf(calendarId.toString()),
            ) == 1
        }.getOrDefault(false)
    }

    private fun getEvent(calendarId: Long, googleEventId: String): CalendarEvent? {
        if (!hasCalendarReadPermission()) return null
        val cursor = runCatching {
            contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                EVENT_PROJECTION,
                "${CalendarContract.Events.CALENDAR_ID} = ? AND ${CalendarContract.Events._ID} = ? AND ${CalendarContract.Events.DELETED} = 0",
                arrayOf(calendarId.toString(), googleEventId),
                null,
            )
        }.getOrNull() ?: return null
        return cursor.use { events ->
            if (events.moveToFirst()) {
                events.toCalendarEvent(calendarId, getCalendarColor(calendarId), Long.MIN_VALUE, Long.MAX_VALUE)
            } else {
                null
            }
        }
    }

    fun getReminderMinutes(googleEventId: String): List<Int> {
        if (!hasCalendarReadPermission()) return emptyList()
        val providerEventId = googleEventId.toLongOrNull() ?: return emptyList()
        val cursor = runCatching {
            contentResolver.query(
                CalendarContract.Reminders.CONTENT_URI,
                REMINDER_PROJECTION,
                "${CalendarContract.Reminders.EVENT_ID} = ?",
                arrayOf(providerEventId.toString()),
                "${CalendarContract.Reminders.MINUTES} ASC",
            )
        }.getOrNull() ?: return emptyList()
        return cursor.use { reminders ->
            buildList {
                while (reminders.moveToNext()) {
                    reminders.getIntOrDefault(REMINDER_MINUTES_INDEX, -1).takeIf { it >= 0 }?.let(::add)
                }
            }.normalizedProviderReminderMinutes()
        }
    }

    private fun getReminderMinutesForEvents(googleEventIds: Collection<String>): Map<String, List<Int>> {
        if (!hasCalendarReadPermission()) return emptyMap()
        val result = mutableMapOf<String, MutableList<Int>>()
        providerEventIdChunks(googleEventIds).forEach { ids ->
            val selection = "${CalendarContract.Reminders.EVENT_ID} IN (${ids.joinToString { "?" }})"
            val cursor = runCatching {
                contentResolver.query(
                    CalendarContract.Reminders.CONTENT_URI,
                    arrayOf(CalendarContract.Reminders.EVENT_ID, CalendarContract.Reminders.MINUTES),
                    selection,
                    ids.toTypedArray(),
                    "${CalendarContract.Reminders.EVENT_ID} ASC, ${CalendarContract.Reminders.MINUTES} ASC",
                )
            }.getOrNull() ?: return@forEach
            cursor.use { reminders ->
                while (reminders.moveToNext()) {
                    val eventId = reminders.getLong(0).toString()
                    val minutes = reminders.getIntOrDefault(1, -1)
                    if (minutes >= 0) result.getOrPut(eventId) { mutableListOf() }.add(minutes)
                }
            }
        }
        return result.mapValues { (_, minutes) -> minutes.normalizedProviderReminderMinutes() }
    }

    private fun replaceReminders(providerEventId: Long, reminderMinutes: List<Int>) {
        val normalizedMinutes = reminderMinutes.normalizedProviderReminderMinutes()
        val eventUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, providerEventId)
        runCatching {
            contentResolver.delete(
                CalendarContract.Reminders.CONTENT_URI,
                "${CalendarContract.Reminders.EVENT_ID} = ?",
                arrayOf(providerEventId.toString()),
            )
            normalizedMinutes.forEach { minutes ->
                contentResolver.insert(
                    CalendarContract.Reminders.CONTENT_URI,
                    ContentValues().apply {
                        put(CalendarContract.Reminders.EVENT_ID, providerEventId)
                        put(CalendarContract.Reminders.MINUTES, minutes)
                        put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
                    },
                )
            }
            contentResolver.update(
                eventUri,
                ContentValues().apply {
                    put(CalendarContract.Events.HAS_ALARM, if (normalizedMinutes.isEmpty()) 0 else 1)
                },
                null,
                null,
            )
        }
    }

    fun getEventColors(calendarId: Long): List<ProviderEventColor> {
        check(hasCalendarReadPermission()) { "Calendar permission required" }
        val account = contentResolver.query(
            ContentUris.withAppendedId(CalendarContract.Calendars.CONTENT_URI, calendarId),
            arrayOf(CalendarContract.Calendars.ACCOUNT_NAME, CalendarContract.Calendars.ACCOUNT_TYPE),
            null, null, null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) to cursor.getString(1) else null
        } ?: throw ProviderColorUnavailableException()
        return contentResolver.query(
            CalendarContract.Colors.CONTENT_URI,
            arrayOf(CalendarContract.Colors.COLOR_KEY, CalendarContract.Colors.COLOR),
            "${CalendarContract.Colors.ACCOUNT_NAME} = ? AND ${CalendarContract.Colors.ACCOUNT_TYPE} = ? AND ${CalendarContract.Colors.COLOR_TYPE} = ?",
            arrayOf(account.first, account.second, CalendarContract.Colors.TYPE_EVENT.toString()),
            CalendarContract.Colors.COLOR_KEY,
        )?.use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val key = cursor.getStringOrNull(0)
                    val color = cursor.getIntOrNull(1)
                    if (!key.isNullOrBlank() && color != null) add(ProviderEventColor(key, colorIntToHex(color)))
                }
            }
        } ?: throw ProviderColorUnavailableException()
    }

    fun validateEventColor(calendarId: Long, event: CalendarEvent) {
        check(hasCalendarWritePermission()) { "Calendar write permission required" }
        eventColorValues(calendarId, event)
    }

    private fun eventColorValues(calendarId: Long, event: CalendarEvent): ContentValues {
        val current = event.googleEventId?.toLongOrNull()?.let { readColorSnapshot(calendarId, it) }
        val currentHex = current?.let { it.color?.let(::colorIntToHex) ?: getCalendarColor(calendarId) }
            ?: if (event.googleEventId == null) getCalendarColor(calendarId) else null
        // Unchanged colors and defaults do not require a palette query.
        val colors = if (event.colorHex == null || event.colorHex.equals(currentHex, true)) emptyList()
            else getEventColors(calendarId)
        return when (val write = providerColorWrite(event.colorHex, currentHex, colors)) {
            ProviderColorWrite.Keep -> ContentValues()
            ProviderColorWrite.Default -> ContentValues().apply {
                putNull(CalendarContract.Events.EVENT_COLOR_KEY)
                putNull(CalendarContract.Events.EVENT_COLOR)
            }
            is ProviderColorWrite.Key -> ContentValues().apply { put(CalendarContract.Events.EVENT_COLOR_KEY, write.key) }
            ProviderColorWrite.Unsupported -> throw ProviderColorUnavailableException()
        }
    }

    private fun readColorSnapshot(calendarId: Long, eventId: Long): ProviderColorSnapshot? =
        contentResolver.query(
            ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId),
            arrayOf(CalendarContract.Events.EVENT_COLOR_KEY, CalendarContract.Events.EVENT_COLOR),
            "${CalendarContract.Events.CALENDAR_ID} = ? AND ${CalendarContract.Events.DELETED} = 0",
            arrayOf(calendarId.toString()), null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) ProviderColorSnapshot(cursor.getStringOrNull(0), cursor.getIntOrNull(1)) else null
        }

    fun changeEventColor(calendarId: Long, event: CalendarEvent): Pair<CalendarEvent, ProviderColorUndo>? {
        if (!hasCalendarWritePermission()) return null
        val eventId = event.googleEventId?.toLongOrNull() ?: return null
        val before = readColorSnapshot(calendarId, eventId) ?: return null
        val values = eventColorValues(calendarId, event)
        if (values.size() == 0) return null
        val (selection, args) = providerColorGuard(calendarId, before)
        if (contentResolver.update(
                ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId), values, selection, args.toTypedArray(),
            ) != 1) return null
        val after = readColorSnapshot(calendarId, eventId) ?: return null
        // Another app may have changed the color after our write. Never offer Undo for its change.
        if (!providerColorMatchesRequest(event.colorHex, values.getAsString(CalendarContract.Events.EVENT_COLOR_KEY), after)) return null
        val updated = getEvent(calendarId, eventId.toString()) ?: return null
        return updated to ProviderColorUndo(calendarId, eventId, before, after)
    }

    fun undoEventColor(undo: ProviderColorUndo): CalendarEvent? {
        if (!hasCalendarWritePermission()) return null
        val values = ContentValues().apply {
            put(CalendarContract.Events.EVENT_COLOR_KEY, undo.before.key)
            // Raw values only restore a pre-existing unkeyed color, never invent a palette color.
            if (undo.before.key.isNullOrEmpty()) {
                undo.before.color?.let { put(CalendarContract.Events.EVENT_COLOR, it) }
                    ?: putNull(CalendarContract.Events.EVENT_COLOR)
            }
        }
        val (selection, args) = providerColorGuard(undo.calendarId, undo.after)
        val changed = contentResolver.update(
            ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, undo.eventId), values, selection,
            args.toTypedArray(),
        )
        return if (changed == 1) getEvent(undo.calendarId, undo.eventId.toString()) else null
    }

    private fun getCalendarColor(calendarId: Long): String {
        val cursor = runCatching {
            contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                arrayOf(CalendarContract.Calendars.CALENDAR_COLOR),
                "${CalendarContract.Calendars._ID} = ?",
                arrayOf(calendarId.toString()),
                null,
            )
        }.getOrNull() ?: return DEFAULT_PROVIDER_COLOR
        return cursor.use { calendars ->
            if (calendars.moveToFirst()) calendars.getColorHex(0) else DEFAULT_PROVIDER_COLOR
        }
    }

    private fun eventValues(calendarId: Long, event: CalendarEvent, includeCalendarId: Boolean): ContentValues {
        return ContentValues().apply {
            if (includeCalendarId) {
                put(CalendarContract.Events.CALENDAR_ID, calendarId)
            }
            put(CalendarContract.Events.TITLE, event.title)
            put(CalendarContract.Events.DESCRIPTION, event.description)
            put(CalendarContract.Events.EVENT_LOCATION, event.location)
            val eventZone = safeProviderZone(event.timeZone)
            val providerStartMs = if (event.isAllDay == 1) {
                convertAllDayBoundary(event.startTimeMs, eventZone, ZoneOffset.UTC)
            } else {
                event.startTimeMs
            }
            put(CalendarContract.Events.DTSTART, providerStartMs)
            put(CalendarContract.Events.EVENT_TIMEZONE, providerEventTimeZone(event.isAllDay, event.timeZone))
            put(CalendarContract.Events.ALL_DAY, event.isAllDay)
            if (event.rrule.isNullOrBlank()) {
                val providerEndMs = if (event.isAllDay == 1) {
                    convertAllDayBoundary(event.endTimeMs, eventZone, ZoneOffset.UTC)
                } else {
                    event.endTimeMs
                }
                put(CalendarContract.Events.DTEND, providerEndMs)
                putNull(CalendarContract.Events.DURATION)
            } else {
                putNull(CalendarContract.Events.DTEND)
                put(CalendarContract.Events.DURATION, event.providerDuration())
            }
            event.rrule?.takeUnless { it.isBlank() }?.let { put(CalendarContract.Events.RRULE, it) }
                ?: putNull(CalendarContract.Events.RRULE)
            providerExdateFromExceptionDates(event.exceptionDates, event.isAllDay, event.timeZone)
                ?.let { put(CalendarContract.Events.EXDATE, it) }
                ?: putNull(CalendarContract.Events.EXDATE)
            put(
                CalendarContract.Events.AVAILABILITY,
                if (event.isGhost) {
                    CalendarContract.Events.AVAILABILITY_FREE
                } else {
                    CalendarContract.Events.AVAILABILITY_BUSY
                },
            )
            put(CalendarContract.Events.STATUS, event.providerStatus ?: CalendarContract.Events.STATUS_CONFIRMED)
            normalizedProviderRdate(event.providerRdate)
                ?.let { put(CalendarContract.Events.RDATE, it) }
                ?: putNull(CalendarContract.Events.RDATE)
        }
    }

    private fun Cursor.toCalendarEvent(
        calendarId: Long,
        calendarColor: String,
        rangeStartMs: Long,
        rangeEndMs: Long,
        reminderMinutes: List<Int> = getReminderMinutes(getLong(EVENT_ID_INDEX).toString()),
        attendees: List<ProviderAttendee> = getAttendees(getLong(EVENT_ID_INDEX).toString()),
    ): CalendarEvent? {
        val providerEventId = getLong(EVENT_ID_INDEX).toString()
        val rawStart = getLongOrNull(EVENT_DTSTART_INDEX) ?: return null
        val rrule = getStringOrNull(EVENT_RRULE_INDEX)
        val rdate = getStringOrNull(EVENT_RDATE_INDEX)
        val rawEnd = providerEventEndTimeMs(
            startTimeMs = rawStart,
            dtEndMs = getLongOrNull(EVENT_DTEND_INDEX),
            duration = getStringOrNull(EVENT_DURATION_INDEX),
            lastDateMs = getLongOrNull(EVENT_LAST_DATE_INDEX),
            rrule = rrule,
        )
        val timeZone = getStringOrNull(EVENT_TIMEZONE_INDEX).takeUnless { it.isNullOrBlank() } ?: TimeZone.getDefault().id
        val isAllDay = getIntOrDefault(EVENT_ALL_DAY_INDEX, 0)
        val zone = safeProviderZone(timeZone)
        val start = if (isAllDay == 1) convertAllDayBoundary(rawStart, ZoneOffset.UTC, zone) else rawStart
        val end = if (isAllDay == 1) convertAllDayBoundary(rawEnd, ZoneOffset.UTC, zone) else rawEnd
        val lastDate = getLongOrNull(EVENT_LAST_DATE_INDEX)?.let { lastDateMs ->
            if (isAllDay == 1) convertAllDayBoundary(lastDateMs, ZoneOffset.UTC, zone) else lastDateMs
        }
        if (!providerEventOverlapsRange(start, end, lastDate, rrule, rdate, rangeStartMs, rangeEndMs)) return null
        val now = System.currentTimeMillis()
        val originalGoogleEventId = getLongOrNull(EVENT_ORIGINAL_ID_INDEX)?.toString()
        val originalInstanceTimeMs = getLongOrNull(EVENT_ORIGINAL_INSTANCE_TIME_INDEX)
        val meetingMetadataJson = encodeProviderMeetingMetadata(
            ProviderMeetingMetadata(
                organizer = getStringOrNull(EVENT_ORGANIZER_INDEX),
                accessLevel = getIntOrNull(EVENT_ACCESS_LEVEL_INDEX),
                availability = getIntOrNull(EVENT_AVAILABILITY_INDEX),
                guestsCanModify = getIntOrNull(EVENT_GUESTS_CAN_MODIFY_INDEX)?.toProviderBoolean(),
                guestsCanInviteOthers = getIntOrNull(EVENT_GUESTS_CAN_INVITE_OTHERS_INDEX)?.toProviderBoolean(),
                guestsCanSeeGuests = getIntOrNull(EVENT_GUESTS_CAN_SEE_GUESTS_INDEX)?.toProviderBoolean(),
                attendees = attendees,
            ),
        )
        return CalendarEvent(
            id = providerEventRoomId(calendarId, providerEventId),
            accountId = providerAccountId(calendarId),
            title = getStringOrNull(EVENT_TITLE_INDEX).takeUnless { it.isNullOrBlank() } ?: "Untitled event",
            description = getStringOrNull(EVENT_DESCRIPTION_INDEX).orEmpty(),
            location = getStringOrNull(EVENT_LOCATION_INDEX).orEmpty(),
            startTimeMs = start,
            endTimeMs = end.coerceAtLeast(start + MIN_EVENT_DURATION_MS),
            timeZone = timeZone,
            isAllDay = isAllDay,
            colorHex = getLongOrNull(EVENT_COLOR_INDEX)?.let { colorIntToHex(it.toInt()) } ?: calendarColor,
            rrule = rrule,
            exceptionDates = exceptionDatesFromProviderExdate(
                exdate = getStringOrNull(EVENT_EXDATE_INDEX),
                isAllDay = getIntOrDefault(EVENT_ALL_DAY_INDEX, 0),
                timeZone = timeZone,
            ),
            source = "GOOGLE",
            googleEventId = providerEventId,
            googleCalendarId = calendarId.toString(),
            syncVersion = providerColorSyncVersion(
                providerSyncVersion(reminderMinutes, meetingMetadataJson),
                getLongOrNull(EVENT_COLOR_INDEX)?.let { colorIntToHex(it.toInt()) },
                calendarColor,
            ),
            isTask = 0,
            isCompleted = 0,
            completedAtMs = null,
            imageUris = "[]",
            voiceNotePath = null,
            createdAtMs = now,
            updatedAtMs = now,
        ).apply {
            providerOriginalGoogleEventId = originalGoogleEventId
            providerOriginalInstanceTimeMs = originalInstanceTimeMs
            providerAvailability = getIntOrDefault(EVENT_AVAILABILITY_INDEX, CalendarContract.Events.AVAILABILITY_BUSY)
            providerStatus = getIntOrDefault(EVENT_STATUS_INDEX, CalendarContract.Events.STATUS_CONFIRMED)
            providerRdate = normalizedProviderRdate(rdate)
            providerMeetingMetadataJson = meetingMetadataJson
            isGhost = providerAvailabilityIsNonBlocking(providerAvailability)
        }
    }

    private fun Cursor.providerSyncVersion(reminderMinutes: List<Int>, meetingMetadataJson: String?): Int {
        var hash = 31 * 17 + PROVIDER_MAPPING_VERSION
        EVENT_HASH_COLUMNS.forEach { index ->
            hash = 31 * hash + getStringOrNull(index).orEmpty().hashCode()
        }
        hash = 31 * hash + reminderMinutes.hashCode()
        hash = 31 * hash + meetingMetadataJson.orEmpty().hashCode()
        return hash
    }

    private fun Cursor.getStringOrNull(index: Int): String? = if (isNull(index)) null else getString(index)

    private fun Cursor.getLongOrNull(index: Int): Long? = if (isNull(index)) null else getLong(index)

    private fun Cursor.getIntOrNull(index: Int): Int? = if (isNull(index)) null else getInt(index)

    private fun Cursor.getIntOrDefault(index: Int, defaultValue: Int): Int = if (isNull(index)) defaultValue else getInt(index)

    private fun Cursor.getColorHex(index: Int): String {
        return getLongOrNull(index)?.let { colorIntToHex(it.toInt()) } ?: NOTHING_RED_HEX
    }

    private fun getAttendees(providerEventId: String): List<ProviderAttendee> {
        val cursor = runCatching {
            contentResolver.query(
                CalendarContract.Attendees.CONTENT_URI,
                ATTENDEE_PROJECTION,
                "${CalendarContract.Attendees.EVENT_ID} = ?",
                arrayOf(providerEventId),
                "${CalendarContract.Attendees.ATTENDEE_NAME} ASC",
            )
        }.getOrNull() ?: return emptyList()
        return cursor.use { attendees ->
            buildList {
                while (attendees.moveToNext()) {
                    val attendee = ProviderAttendee(
                        name = attendees.getStringOrNull(ATTENDEE_NAME_INDEX),
                        email = attendees.getStringOrNull(ATTENDEE_EMAIL_INDEX),
                        status = attendees.getIntOrNull(ATTENDEE_STATUS_INDEX),
                        type = attendees.getIntOrNull(ATTENDEE_TYPE_INDEX),
                        relationship = attendees.getIntOrNull(ATTENDEE_RELATIONSHIP_INDEX),
                    )
                    if (attendee.isGuestAttendee()) add(attendee)
                }
            }
        }
    }

    private fun getAttendeesForEvents(googleEventIds: Collection<String>): Map<String, List<ProviderAttendee>> {
        if (!hasCalendarReadPermission()) return emptyMap()
        val result = mutableMapOf<String, MutableList<ProviderAttendee>>()
        providerEventIdChunks(googleEventIds).forEach { ids ->
            val selection = "${CalendarContract.Attendees.EVENT_ID} IN (${ids.joinToString { "?" }})"
            val cursor = runCatching {
                contentResolver.query(
                    CalendarContract.Attendees.CONTENT_URI,
                    arrayOf(
                        CalendarContract.Attendees.EVENT_ID,
                        CalendarContract.Attendees.ATTENDEE_NAME,
                        CalendarContract.Attendees.ATTENDEE_EMAIL,
                        CalendarContract.Attendees.ATTENDEE_STATUS,
                        CalendarContract.Attendees.ATTENDEE_TYPE,
                        CalendarContract.Attendees.ATTENDEE_RELATIONSHIP,
                    ),
                    selection,
                    ids.toTypedArray(),
                    "${CalendarContract.Attendees.EVENT_ID} ASC, ${CalendarContract.Attendees.ATTENDEE_NAME} ASC",
                )
            }.getOrNull() ?: return@forEach
            cursor.use { attendees ->
                while (attendees.moveToNext()) {
                    val eventId = attendees.getLong(0).toString()
                    val attendee = ProviderAttendee(
                        name = attendees.getStringOrNull(1),
                        email = attendees.getStringOrNull(2),
                        status = attendees.getIntOrNull(3),
                        type = attendees.getIntOrNull(4),
                        relationship = attendees.getIntOrNull(5),
                    )
                    if (attendee.isGuestAttendee()) {
                        result.getOrPut(eventId) { mutableListOf() }.add(attendee)
                    }
                }
            }
        }
        return result
    }

    private fun providerEventIdChunks(googleEventIds: Collection<String>): List<List<String>> {
        return googleEventIds
            .mapNotNull { it.toLongOrNull()?.toString() }
            .distinct()
            .chunked(PROVIDER_QUERY_CHUNK_SIZE)
    }

    companion object {
        private const val DEFAULT_EVENT_DURATION_MS = 60 * 60 * 1000L
        private const val MIN_EVENT_DURATION_MS = 60 * 1000L
        private const val PROVIDER_SORT_OFFSET = 100
        private const val PROVIDER_QUERY_CHUNK_SIZE = 500
        private const val PROVIDER_MAPPING_VERSION = 2

        private val CALENDAR_PROJECTION = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_TYPE,
            CalendarContract.Calendars.CALENDAR_COLOR,
            CalendarContract.Calendars.VISIBLE,
            "calendar_access_level",
        )
        private const val CALENDAR_ID_INDEX = 0
        private const val CALENDAR_ACCOUNT_NAME_INDEX = 1
        private const val CALENDAR_DISPLAY_NAME_INDEX = 2
        private const val CALENDAR_ACCOUNT_TYPE_INDEX = 3
        private const val CALENDAR_COLOR_INDEX = 4
        private const val CALENDAR_VISIBLE_INDEX = 5
        private const val CALENDAR_ACCESS_LEVEL_INDEX = 6

        private val EVENT_PROJECTION = arrayOf(
            CalendarContract.Events._ID,
            CalendarContract.Events.TITLE,
            CalendarContract.Events.DESCRIPTION,
            CalendarContract.Events.EVENT_LOCATION,
            CalendarContract.Events.DTSTART,
            CalendarContract.Events.DTEND,
            CalendarContract.Events.EVENT_TIMEZONE,
            CalendarContract.Events.ALL_DAY,
            CalendarContract.Events.EVENT_COLOR,
            CalendarContract.Events.RRULE,
            CalendarContract.Events.LAST_DATE,
            CalendarContract.Events.DURATION,
            CalendarContract.Events.EXDATE,
            CalendarContract.Events.ORIGINAL_ID,
            CalendarContract.Events.ORIGINAL_INSTANCE_TIME,
            CalendarContract.Events.AVAILABILITY,
            CalendarContract.Events.STATUS,
            CalendarContract.Events.RDATE,
            CalendarContract.Events.ORGANIZER,
            CalendarContract.Events.ACCESS_LEVEL,
            CalendarContract.Events.GUESTS_CAN_MODIFY,
            CalendarContract.Events.GUESTS_CAN_INVITE_OTHERS,
            CalendarContract.Events.GUESTS_CAN_SEE_GUESTS,
        )
        private const val EVENT_ID_INDEX = 0
        private const val EVENT_TITLE_INDEX = 1
        private const val EVENT_DESCRIPTION_INDEX = 2
        private const val EVENT_LOCATION_INDEX = 3
        private const val EVENT_DTSTART_INDEX = 4
        private const val EVENT_DTEND_INDEX = 5
        private const val EVENT_TIMEZONE_INDEX = 6
        private const val EVENT_ALL_DAY_INDEX = 7
        private const val EVENT_COLOR_INDEX = 8
        private const val EVENT_RRULE_INDEX = 9
        private const val EVENT_LAST_DATE_INDEX = 10
        private const val EVENT_DURATION_INDEX = 11
        private const val EVENT_EXDATE_INDEX = 12
        private const val EVENT_ORIGINAL_ID_INDEX = 13
        private const val EVENT_ORIGINAL_INSTANCE_TIME_INDEX = 14
        private const val EVENT_AVAILABILITY_INDEX = 15
        private const val EVENT_STATUS_INDEX = 16
        private const val EVENT_RDATE_INDEX = 17
        private const val EVENT_ORGANIZER_INDEX = 18
        private const val EVENT_ACCESS_LEVEL_INDEX = 19
        private const val EVENT_GUESTS_CAN_MODIFY_INDEX = 20
        private const val EVENT_GUESTS_CAN_INVITE_OTHERS_INDEX = 21
        private const val EVENT_GUESTS_CAN_SEE_GUESTS_INDEX = 22
        private val EVENT_HASH_COLUMNS = EVENT_PROJECTION.indices.toList()

        private val REMINDER_PROJECTION = arrayOf(
            CalendarContract.Reminders.MINUTES,
        )
        private const val REMINDER_MINUTES_INDEX = 0

        private val ATTENDEE_PROJECTION = arrayOf(
            CalendarContract.Attendees.ATTENDEE_NAME,
            CalendarContract.Attendees.ATTENDEE_EMAIL,
            CalendarContract.Attendees.ATTENDEE_STATUS,
            CalendarContract.Attendees.ATTENDEE_TYPE,
            CalendarContract.Attendees.ATTENDEE_RELATIONSHIP,
        )
        private const val ATTENDEE_NAME_INDEX = 0
        private const val ATTENDEE_EMAIL_INDEX = 1
        private const val ATTENDEE_STATUS_INDEX = 2
        private const val ATTENDEE_TYPE_INDEX = 3
        private const val ATTENDEE_RELATIONSHIP_INDEX = 4
    }
}

fun providerAccountId(calendarId: Long): String = "provider-calendar-$calendarId"

fun providerCalendarId(accountId: String): Long? = accountId.substringAfter("provider-calendar-", "").toLongOrNull()

fun providerEventRoomId(calendarId: Long, eventId: String): String = "provider-calendar-$calendarId-event-$eventId"

private const val DEFAULT_PROVIDER_COLOR = NOTHING_RED_HEX
private const val PROVIDER_UTC_TIMEZONE = "UTC"

private fun colorIntToHex(color: Int): String = "#%06X".format(0xFFFFFF and color)

internal fun CalendarEvent.providerDuration(): String {
    return if (isAllDay == 1) {
        val dayMs = 24L * 60L * 60L * 1000L
        val days = ((endTimeMs - startTimeMs).coerceAtLeast(dayMs) + dayMs - 1L) / dayMs
        "P${days}D"
    } else {
        val seconds = ((endTimeMs - startTimeMs).coerceAtLeast(60_000L)) / 1000L
        "PT${seconds}S"
    }
}

internal fun List<Int>.normalizedProviderReminderMinutes(): List<Int> {
    return distinct().filter { it >= 0 }.sorted()
}

internal fun providerAvailabilityIsNonBlocking(availability: Int?): Boolean {
    return availability == CalendarContract.Events.AVAILABILITY_FREE
}

internal fun providerStatusIsCancelled(status: Int?): Boolean {
    return status == CalendarContract.Events.STATUS_CANCELED
}

private fun Int.toProviderBoolean(): Boolean = this != 0

internal fun normalizedProviderRdate(rdate: String?): String? {
    return rdate?.trim()?.takeIf { it.isNotBlank() }
}

fun providerReminderAlarmRequestCode(eventId: String, minutes: Int): Int {
    return "$eventId-$minutes".hashCode().absoluteValue
}

internal fun providerExdateFromExceptionDates(exceptionDates: String, isAllDay: Int, timeZone: String): String? {
    val zone = safeProviderZone(timeZone)
    val exceptions = exceptionDates
        .removePrefix("[")
        .removeSuffix("]")
        .split(',')
        .mapNotNull { it.trim().toLongOrNull() }
        .distinct()
        .sorted()
    if (exceptions.isEmpty()) return null
    return exceptions.joinToString(",") { ms ->
        val instant = Instant.ofEpochMilli(ms)
        if (isAllDay == 1) {
            PROVIDER_DATE_ONLY.format(instant.atZone(zone).toLocalDate())
        } else {
            PROVIDER_UTC_STAMP.format(instant)
        }
    }
}

internal fun providerCanceledOccurrenceDuration(startTimeMs: Long, endTimeMs: Long, isAllDay: Int): String {
    val durationMs = (endTimeMs - startTimeMs).coerceAtLeast(1_000L)
    return if (isAllDay == 1) {
        val dayMs = 24L * 60L * 60L * 1_000L
        "P${((durationMs + dayMs - 1L) / dayMs).coerceAtLeast(1L)}D"
    } else {
        "P${((durationMs + 999L) / 1_000L).coerceAtLeast(1L)}S"
    }
}

internal fun providerCanceledOccurrenceTime(occurrenceStartMs: Long, isAllDay: Int, timeZone: String): Long {
    return if (isAllDay == 1) {
        convertAllDayBoundary(occurrenceStartMs, safeProviderZone(timeZone), ZoneOffset.UTC)
    } else {
        occurrenceStartMs
    }
}

internal fun exceptionDatesFromProviderExdate(exdate: String?, isAllDay: Int, timeZone: String): String {
    val zone = safeProviderZone(timeZone)
    val values = exdate
        ?.split(',')
        ?.mapNotNull { token -> parseProviderDateToken(token.trim(), isAllDay, zone) }
        ?.distinct()
        ?.sorted()
        .orEmpty()
    return values.joinToString(separator = ",", prefix = "[", postfix = "]")
}

internal fun providerRdateStartTimes(rdate: String?, isAllDay: Int, timeZone: String): List<Long> {
    val zone = safeProviderZone(timeZone)
    return rdate
        ?.split(',')
        ?.mapNotNull { token -> parseProviderDateToken(token.trim(), isAllDay, zone) }
        ?.distinct()
        ?.sorted()
        .orEmpty()
}

internal fun providerEventEndTimeMs(
    startTimeMs: Long,
    dtEndMs: Long?,
    duration: String?,
    lastDateMs: Long?,
    rrule: String?,
): Long {
    dtEndMs?.let { return it }
    providerDurationMillis(duration)?.let { return startTimeMs + it }
    if (rrule.isNullOrBlank()) {
        lastDateMs?.let { return it }
    }
    return startTimeMs + DEFAULT_PROVIDER_EVENT_DURATION_MS
}

/**
 * Checks a provider master row against the requested range without treating a recurring
 * series' historical DTSTART as its only occurrence.
 */
internal fun providerEventOverlapsRange(
    startTimeMs: Long,
    endTimeMs: Long,
    lastDateMs: Long?,
    rrule: String?,
    rdate: String?,
    rangeStartMs: Long,
    rangeEndMs: Long,
): Boolean {
    val hasRecurrence = !rrule.isNullOrBlank() || !rdate.isNullOrBlank()
    if (!hasRecurrence) return endTimeMs >= rangeStartMs && startTimeMs < rangeEndMs
    if (startTimeMs >= rangeEndMs) return false
    return !rdate.isNullOrBlank() || lastDateMs == null || lastDateMs >= rangeStartMs
}

internal fun providerDurationMillis(duration: String?): Long? {
    val value = duration?.trim()?.uppercase().takeUnless { it.isNullOrBlank() } ?: return null
    ANDROID_SECONDS_DURATION_PATTERN.matchEntire(value)?.groupValues?.get(1)?.toLongOrNull()?.let { seconds ->
        return seconds.takeIf { it > 0L && it <= Long.MAX_VALUE / 1_000L }?.times(1_000L)
    }
    val match = PROVIDER_DURATION_PATTERN.matchEntire(value) ?: return null
    val weeks = match.groupValues[1].toLongOrNull() ?: 0L
    val days = match.groupValues[2].toLongOrNull() ?: 0L
    val hours = match.groupValues[3].toLongOrNull() ?: 0L
    val minutes = match.groupValues[4].toLongOrNull() ?: 0L
    val seconds = match.groupValues[5].toLongOrNull() ?: 0L
    val totalSeconds = weeks * 7L * 24L * 60L * 60L +
        days * 24L * 60L * 60L +
        hours * 60L * 60L +
        minutes * 60L +
        seconds
    return totalSeconds.takeIf { it > 0L }?.times(1000L)
}

private const val DEFAULT_PROVIDER_EVENT_DURATION_MS = 60 * 60 * 1000L
private val ANDROID_SECONDS_DURATION_PATTERN = Regex("""P(\d+)S""")

private val PROVIDER_DURATION_PATTERN =
    Regex("""P(?:(\d+)W)?(?:(\d+)D)?(?:T(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?)?""")

private val PROVIDER_UTC_STAMP: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC)
private val PROVIDER_LOCAL_STAMP: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")
private val PROVIDER_DATE_ONLY: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyyMMdd")

private fun parseProviderDateToken(token: String, isAllDay: Int, zone: ZoneId): Long? {
    if (token.isBlank()) return null
    if (isAllDay == 1 || (token.length == 8 && !token.contains('T'))) {
        val date = runCatching { LocalDate.parse(token, PROVIDER_DATE_ONLY) }.getOrNull() ?: return null
        return date.atStartOfDay(zone).toInstant().toEpochMilli()
    }
    if (token.endsWith("Z", ignoreCase = true)) {
        val dateTime = runCatching { LocalDateTime.parse(token.uppercase(), PROVIDER_UTC_STAMP) }.getOrNull() ?: return null
        return dateTime.toInstant(ZoneOffset.UTC).toEpochMilli()
    }
    val localDateTime = runCatching { LocalDateTime.parse(token, PROVIDER_LOCAL_STAMP) }.getOrNull() ?: return null
    return localDateTime.atZone(zone).toInstant().toEpochMilli()
}

private fun safeProviderZone(id: String): ZoneId {
    return runCatching { ZoneId.of(id) }.getOrDefault(ZoneId.systemDefault())
}

internal fun providerEventTimeZone(isAllDay: Int, timeZone: String): String {
    return if (isAllDay == 1) PROVIDER_UTC_TIMEZONE else timeZone
}

/** Converts an all-day boundary by calendar date, never by elapsed milliseconds. */
internal fun convertAllDayBoundary(timeMs: Long, sourceZone: ZoneId, targetZone: ZoneId): Long {
    val date = Instant.ofEpochMilli(timeMs).atZone(sourceZone).toLocalDate()
    return date.atStartOfDay(targetZone).toInstant().toEpochMilli()
}
