package com.dotfield.dotcal.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CalendarDao : ReminderCenterStore {
    @Query("UPDATE calendar_events SET colorHex = :newColor, syncVersion = 0, updatedAtMs = :now WHERE id = :eventId AND colorHex IS :expectedColor")
    suspend fun updateColorIfCurrent(eventId: String, expectedColor: String?, newColor: String?, now: Long): Int

    @Query("SELECT * FROM calendar_accounts ORDER BY sortOrder ASC")
    fun observeAccounts(): Flow<List<CalendarAccount>>

    @Query("SELECT * FROM calendar_accounts ORDER BY sortOrder ASC")
    suspend fun getAccountsForWidgetConfig(): List<CalendarAccount>

    @Query("SELECT * FROM sync_metadata ORDER BY lastSyncMs DESC")
    fun observeSyncMetadata(): Flow<List<SyncMetadata>>

    @Query(
        """
        SELECT calendar_events.* FROM calendar_events
        INNER JOIN calendar_accounts ON calendar_accounts.id = calendar_events.accountId
        WHERE calendar_events.isTask = 0
        AND calendar_accounts.isVisible = 1
        AND (
            (startTimeMs < :rangeEndMs AND endTimeMs >= :rangeStartMs)
            OR (rrule IS NOT NULL AND rrule != '' AND startTimeMs < :rangeEndMs)
        )
        ORDER BY calendar_events.startTimeMs ASC
        """,
    )
    fun observeEvents(rangeStartMs: Long, rangeEndMs: Long): Flow<List<CalendarEvent>>

    @Query(
        """
        SELECT calendar_events.* FROM calendar_events
        INNER JOIN calendar_accounts ON calendar_accounts.id = calendar_events.accountId
        WHERE calendar_events.isTask = 0
        AND calendar_events.isAllDay = 0
        AND calendar_events.isCompleted = 0
        AND calendar_events.source != 'BIRTHDAY'
        AND calendar_accounts.isVisible = 1
        AND (
            (startTimeMs < :rangeEndMs AND endTimeMs > :rangeStartMs)
            OR (rrule IS NOT NULL AND rrule != '' AND startTimeMs < :rangeEndMs)
        )
        ORDER BY calendar_events.startTimeMs ASC
        """,
    )
    suspend fun getVisibleTimedEventsForConflictWarning(rangeStartMs: Long, rangeEndMs: Long): List<CalendarEvent>

    @Query("SELECT * FROM calendar_accounts WHERE id = :accountId LIMIT 1")
    suspend fun getAccount(accountId: String): CalendarAccount?

    @Query("SELECT MAX(sortOrder) FROM calendar_accounts")
    suspend fun getMaxAccountSortOrder(): Int?

    @Query("SELECT id FROM calendar_accounts WHERE id LIKE 'holiday-%' ORDER BY sortOrder ASC")
    fun observeHolidayAccountIds(): Flow<List<String>>

    @Query("SELECT * FROM calendar_events WHERE id = :eventId LIMIT 1")
    suspend fun getEvent(eventId: String): CalendarEvent?

    /**
     * All user-owned master rows (events + tasks) for ICS export. Excludes read-only generated
     * calendars (birthdays, holidays) and Google-synced rows which are re-created by their sources.
     */
    @Query(
        """
        SELECT * FROM calendar_events
        WHERE source NOT IN ('BIRTHDAY', 'HOLIDAY', 'GOOGLE')
        ORDER BY isTask ASC, startTimeMs ASC
        """,
    )
    suspend fun getAllUserEventsForExport(): List<CalendarEvent>

    /**
     * Global Search: master rows (events + tasks) from visible calendars whose title,
     * description, or location matches the query. Excludes generated BIRTHDAY/HOLIDAY rows
     * (noise). Recurring events return their single master row (not per-occurrence). Read-only
     * query — no schema change. Private Vault filtering is applied in the repository.
     */
    @Query(
        """
        SELECT calendar_events.* FROM calendar_events
        INNER JOIN calendar_accounts ON calendar_accounts.id = calendar_events.accountId
        WHERE calendar_accounts.isVisible = 1
        AND calendar_events.source NOT IN ('BIRTHDAY', 'HOLIDAY')
        AND (
            calendar_events.title LIKE '%' || :q || '%'
            OR calendar_events.description LIKE '%' || :q || '%'
            OR calendar_events.location LIKE '%' || :q || '%'
        )
        AND (
            :type = 'All'
            OR (:type = 'Events' AND calendar_events.isTask = 0)
            OR (:type = 'Tasks' AND calendar_events.isTask = 1)
        )
        AND (:accountId IS NULL OR calendar_events.accountId = :accountId)
        AND (
            :taskStatus = 'Any'
            OR (:taskStatus = 'Pending' AND calendar_events.isTask = 1 AND calendar_events.isCompleted = 0)
            OR (:taskStatus = 'Completed' AND calendar_events.isTask = 1 AND (
                calendar_events.isCompleted = 1
                OR (calendar_events.rrule IS NOT NULL AND calendar_events.rrule != '')
            ))
        )
        AND (
            :dateRange = 'AnyTime'
            OR calendar_events.id IN (:providerRdateIds)
            OR (
                calendar_events.rrule IS NOT NULL
                AND calendar_events.rrule != ''
                AND calendar_events.startTimeMs < :rangeEndMs
            )
            OR (:dateRange = 'Upcoming' AND calendar_events.startTimeMs > 0 AND calendar_events.endTimeMs > :rangeStartMs)
            OR (:dateRange = 'Past' AND calendar_events.startTimeMs > 0 AND calendar_events.endTimeMs <= :rangeEndMs)
            OR (
                :dateRange IN ('ThisWeek', 'ThisMonth')
                AND calendar_events.startTimeMs >= :rangeStartMs
                AND calendar_events.startTimeMs < :rangeEndMs
            )
        )
        ORDER BY calendar_events.startTimeMs DESC
        """,
    )
    suspend fun searchUserEvents(
        q: String,
        type: String,
        accountId: String?,
        taskStatus: String,
        dateRange: String,
        rangeStartMs: Long,
        rangeEndMs: Long,
        providerRdateIds: List<String>,
    ): List<CalendarEvent>

    /**
     * "On This Day" candidates: master event rows (no per-occurrence expansion) from visible
     * calendars whose start is strictly before the target day. Personal events + birthdays only;
     * holidays repeat every year and would spam the card, so they are excluded. Tasks are not
     * memories. Month/day matching, leap-day handling, and anniversary math happen in Kotlin.
     */
    @Query(
        """
        SELECT calendar_events.* FROM calendar_events
        INNER JOIN calendar_accounts ON calendar_accounts.id = calendar_events.accountId
        WHERE calendar_events.isTask = 0
        AND calendar_accounts.isVisible = 1
        AND calendar_events.source != 'HOLIDAY'
        AND calendar_events.startTimeMs < :targetDayStartMs
        ORDER BY calendar_events.startTimeMs DESC
        """,
    )
    fun observeOnThisDayCandidates(targetDayStartMs: Long): Flow<List<CalendarEvent>>

    @Query("SELECT * FROM event_reminders WHERE eventId = :eventId ORDER BY triggerAtMs ASC")
    suspend fun getRemindersForEvent(eventId: String): List<EventReminder>

    @Query(
        """
        SELECT event_reminders.* FROM event_reminders
        INNER JOIN calendar_events ON calendar_events.id = event_reminders.eventId
        WHERE calendar_events.source = 'BIRTHDAY'
        """,
    )
    suspend fun getBirthdayReminders(): List<EventReminder>

    @Query("SELECT * FROM event_reminders WHERE alarmRequestCode = :alarmRequestCode LIMIT 1")
    suspend fun getReminderByRequestCode(alarmRequestCode: Int): EventReminder?

    @Query(
        """
        SELECT * FROM event_reminders
        WHERE isDelivered = 0 AND triggerAtMs > :nowMs
        ORDER BY triggerAtMs ASC
        """,
    )
    suspend fun getFutureUndeliveredReminders(nowMs: Long): List<EventReminder>

    @Query("SELECT * FROM event_reminders WHERE isDelivered = 0 ORDER BY triggerAtMs ASC")
    suspend fun getUndeliveredReminders(): List<EventReminder>

    @Query("UPDATE event_reminders SET triggerAtMs = :triggerAtMs, isDelivered = 0 WHERE id = :reminderId")
    override suspend fun rescheduleReminder(reminderId: Long, triggerAtMs: Long)

    @Query(
        """
        SELECT calendar_events.* FROM calendar_events
        INNER JOIN calendar_accounts ON calendar_accounts.id = calendar_events.accountId
        WHERE calendar_accounts.isVisible = 1
        AND (:accountId IS NULL OR calendar_events.accountId = :accountId)
        AND calendar_events.isTask = 0
        AND (
            (calendar_events.startTimeMs < :rangeEndMs AND calendar_events.endTimeMs >= :rangeStartMs)
            OR (calendar_events.rrule IS NOT NULL AND calendar_events.rrule != '' AND calendar_events.startTimeMs < :rangeEndMs)
        )
        ORDER BY calendar_events.startTimeMs ASC
        """,
    )
    suspend fun getVisibleEventsForWidget(rangeStartMs: Long, rangeEndMs: Long, accountId: String?): List<CalendarEvent>

    @Query(
        """
        SELECT * FROM calendar_events
        WHERE isTask = 1
        AND (:accountId IS NULL OR accountId = :accountId)
        AND startTimeMs > 0
        AND startTimeMs < :rangeEndMs
        AND (
            isCompleted = 0
            OR startTimeMs >= :rangeStartMs
            OR (rrule IS NOT NULL AND rrule != '')
        )
        ORDER BY isCompleted ASC, startTimeMs ASC
        """,
    )
    suspend fun getTasksForWidget(rangeStartMs: Long, rangeEndMs: Long, accountId: String?): List<CalendarEvent>

    @Query(
        """
        SELECT * FROM calendar_events
        WHERE isTask = 1
        ORDER BY isCompleted ASC, startTimeMs ASC
        """,
    )
    fun observeTasks(): Flow<List<CalendarEvent>>

    @Query(
        """
        SELECT * FROM calendar_events
        WHERE isTask = 1 AND startTimeMs BETWEEN :dayStartMs AND :dayEndMs
        ORDER BY isCompleted ASC, startTimeMs ASC
        """,
    )
    fun observeTodayTasks(dayStartMs: Long, dayEndMs: Long): Flow<List<CalendarEvent>>

    @Query(
        """
        SELECT * FROM calendar_events
        WHERE isTask = 1 AND isCompleted = 0 AND startTimeMs > :nowMs
        ORDER BY startTimeMs ASC
        """,
    )
    fun observeUpcomingTasks(nowMs: Long): Flow<List<CalendarEvent>>

    @Query(
        """
        SELECT * FROM calendar_events
        WHERE isTask = 1 AND isCompleted = 1
        ORDER BY completedAtMs DESC, startTimeMs ASC
        """,
    )
    fun observeCompletedTasks(): Flow<List<CalendarEvent>>

    @Query(
        """
        UPDATE calendar_events
        SET isCompleted = :isCompleted,
            completedAtMs = :completedAtMs,
            updatedAtMs = :updatedAtMs
        WHERE id = :eventId AND isTask = 1
        """,
    )
    suspend fun updateTaskCompletion(
        eventId: String,
        isCompleted: Int,
        completedAtMs: Long?,
        updatedAtMs: Long,
    )

    @Query("SELECT * FROM event_reminders ORDER BY triggerAtMs ASC")
    fun observeReminders(): Flow<List<EventReminder>>

    @Query(
        """
        SELECT event_reminders.id AS reminderId,
               event_reminders.eventId AS eventId,
               calendar_events.title AS eventTitle,
               calendar_events.startTimeMs AS eventStartTimeMs,
               calendar_events.isTask AS isTask,
               event_reminders.minutesBefore AS minutesBefore,
               event_reminders.triggerAtMs AS triggerAtMs,
               event_reminders.alarmRequestCode AS alarmRequestCode,
               event_reminders.isDelivered AS isDelivered
        FROM event_reminders
        INNER JOIN calendar_events ON calendar_events.id = event_reminders.eventId
        WHERE event_reminders.isDelivered = 0
        ORDER BY event_reminders.triggerAtMs ASC
        """,
    )
    fun observeReminderCenterItems(): Flow<List<ReminderCenterItem>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAccountIfAbsent(account: CalendarAccount)

    @Query(
        """
        UPDATE calendar_accounts
        SET accountName = :accountName,
            displayName = :displayName,
            accountType = :accountType,
            color = :color,
            isVisible = :isVisible,
            isPrimary = :isPrimary,
            sortOrder = :sortOrder,
            accessLevel = :accessLevel
        WHERE id = :id
        """,
    )
    suspend fun updateAccount(
        id: String,
        accountName: String,
        displayName: String,
        accountType: String,
        color: String,
        isVisible: Int,
        isPrimary: Int,
        sortOrder: Int,
        accessLevel: Int,
    )

    @Query("UPDATE calendar_accounts SET isVisible = :isVisible WHERE id = :accountId")
    suspend fun updateAccountVisibility(accountId: String, isVisible: Int)

    @Transaction
    suspend fun upsertAccountPreservingEvents(account: CalendarAccount) {
        insertAccountIfAbsent(account)
        updateAccount(
            id = account.id,
            accountName = account.accountName,
            displayName = account.displayName,
            accountType = account.accountType,
            color = account.color,
            isVisible = account.isVisible,
            isPrimary = account.isPrimary,
            sortOrder = account.sortOrder,
            accessLevel = account.accessLevel,
        )
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvent(event: CalendarEvent)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvents(events: List<CalendarEvent>)

    @Query(
        """
        SELECT * FROM calendar_events
        WHERE source = 'GOOGLE'
        AND googleCalendarId = :googleCalendarId
        AND startTimeMs < :rangeEndMs
        AND endTimeMs >= :rangeStartMs
        """,
    )
    suspend fun getGoogleEventsInRange(
        googleCalendarId: String,
        rangeStartMs: Long,
        rangeEndMs: Long,
    ): List<CalendarEvent>

    @Query(
        """
        SELECT * FROM calendar_events
        WHERE source = 'GOOGLE'
        AND googleEventId IN (:googleEventIds)
        """,
    )
    suspend fun getGoogleEventsByGoogleIds(googleEventIds: List<String>): List<CalendarEvent>

    @Query("DELETE FROM event_reminders WHERE eventId = :eventId")
    suspend fun deleteRemindersForEvent(eventId: String)

    @Query("DELETE FROM calendar_events WHERE id = :eventId")
    suspend fun deleteEvent(eventId: String)

    @Query("DELETE FROM calendar_accounts WHERE id = :accountId")
    suspend fun deleteAccount(accountId: String)

    @Query("DELETE FROM calendar_events WHERE source = 'BIRTHDAY'")
    suspend fun deleteBirthdayEvents()

    @Query("DELETE FROM calendar_events WHERE id IN (:eventIds)")
    suspend fun deleteEvents(eventIds: List<String>)

    @Transaction
    suspend fun deleteEventsIfCurrent(expectedEvents: List<CalendarEvent>): Boolean {
        if (expectedEvents.isEmpty()) return false
        expectedEvents.forEach { expected ->
            if (getEvent(expected.id) != expected) return false
        }
        deleteEvents(expectedEvents.map(CalendarEvent::id))
        return true
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminders(reminders: List<EventReminder>)

    @Transaction
    suspend fun replaceEventsAndRemindersIfCurrent(
        expectedEvents: List<CalendarEvent>,
        expectedReminders: List<EventReminder>,
        replacementEvents: List<CalendarEvent>,
        replacementReminders: List<EventReminder>,
    ): Boolean {
        require(expectedEvents.isNotEmpty())
        require(expectedEvents.mapTo(mutableSetOf(), CalendarEvent::id) == replacementEvents.mapTo(mutableSetOf(), CalendarEvent::id))
        val expectedRemindersByEvent = expectedReminders.groupBy(EventReminder::eventId)
        expectedEvents.forEach { expected ->
            if (getEvent(expected.id) != expected) return false
            if (getRemindersForEvent(expected.id) != expectedRemindersByEvent[expected.id].orEmpty()) return false
        }
        upsertEvents(replacementEvents)
        expectedEvents.forEach { deleteRemindersForEvent(it.id) }
        if (replacementReminders.isNotEmpty()) insertReminders(replacementReminders)
        return true
    }

    @Query("UPDATE event_reminders SET isDelivered = 1 WHERE alarmRequestCode = :alarmRequestCode")
    override suspend fun markReminderDelivered(alarmRequestCode: Int)

    @Query("DELETE FROM event_reminders WHERE id = :reminderId")
    override suspend fun deleteReminder(reminderId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDeletedEventLog(deletedEventLog: DeletedEventLog)

    @Query("SELECT googleEventId FROM deleted_event_log WHERE googleEventId IN (:googleEventIds)")
    suspend fun getDeletedGoogleEventIds(googleEventIds: List<String>): List<String>

    @Query("DELETE FROM deleted_event_log WHERE deletedAtMs < :cutoffMs")
    suspend fun deleteOldDeletedEventLogs(cutoffMs: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyncMetadata(syncMetadata: SyncMetadata)

    @Transaction
    suspend fun applyProviderCalendarSync(
        account: CalendarAccount,
        upserts: List<CalendarEvent>,
        remindersByEventId: Map<String, List<EventReminder>>,
        deleteIds: List<String>,
        metadata: SyncMetadata,
        tombstoneCutoffMs: Long,
    ) {
        upsertAccountPreservingEvents(account)
        if (upserts.isNotEmpty()) upsertEvents(upserts)
        remindersByEventId.forEach { (eventId, reminders) ->
            deleteRemindersForEvent(eventId)
            if (reminders.isNotEmpty()) insertReminders(reminders)
        }
        if (deleteIds.isNotEmpty()) deleteEvents(deleteIds)
        deleteOldDeletedEventLogs(tombstoneCutoffMs)
        upsertSyncMetadata(metadata)
    }

    @Transaction
    suspend fun replaceBirthdayCalendar(
        account: CalendarAccount,
        events: List<CalendarEvent>,
        reminders: List<EventReminder>,
    ) {
        upsertAccountPreservingEvents(account)
        deleteBirthdayEvents()
        if (events.isNotEmpty()) upsertEvents(events)
        if (reminders.isNotEmpty()) insertReminders(reminders)
    }

    @Transaction
    suspend fun upsertHolidayCalendar(
        account: CalendarAccount,
        events: List<CalendarEvent>,
    ) {
        upsertAccountPreservingEvents(account)
        if (events.isNotEmpty()) upsertEvents(events)
    }
}
