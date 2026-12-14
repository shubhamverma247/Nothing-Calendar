package com.dotfield.dotcal.data.tasks

import com.dotfield.dotcal.data.CalendarDao
import com.dotfield.dotcal.data.CalendarEvent
import com.dotfield.dotcal.data.RECURRENCE_OCCURRENCE_SEPARATOR
import com.dotfield.dotcal.data.isRecurrenceOccurrence
import com.dotfield.dotcal.data.recurrence.expandRecurringEvents
import com.dotfield.dotcal.data.sidestore.SharedSideStore
import java.time.Instant
import java.time.ZoneId

internal object TaskOccurrenceCompletion {
    const val Namespace = "task_occurrence_completion"
}

internal fun taskOccurrenceCompletionKeysToRemove(
    task: CalendarEvent,
    completions: Map<String, String>,
): Set<String> {
    val prefix = task.id + RECURRENCE_OCCURRENCE_SEPARATOR
    val taskKeys = completions.keys.filterTo(linkedSetOf()) { it.startsWith(prefix) }
    if (taskKeys.isEmpty()) return emptySet()
    if (task.isTask != 1 || task.rrule.isNullOrBlank()) return taskKeys

    val zoneId = runCatching { ZoneId.of(task.timeZone) }.getOrDefault(ZoneId.systemDefault())
    val occurrenceDates = taskKeys.mapNotNull { key ->
        key.removePrefix(prefix).toLongOrNull()?.let { Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate() }
    }
    if (occurrenceDates.isEmpty()) return taskKeys
    val validKeys = expandRecurringEvents(
        events = listOf(task),
        rangeStart = occurrenceDates.minOrNull()!!,
        rangeEndExclusive = occurrenceDates.maxOrNull()!!.plusDays(1),
    ).mapTo(hashSetOf()) { it.id }
    return taskKeys - validKeys
}

internal suspend fun pruneTaskOccurrenceCompletions(
    sideStore: SharedSideStore,
    task: CalendarEvent,
) {
    val keysToRemove = taskOccurrenceCompletionKeysToRemove(
        task = task,
        completions = sideStore.readNamespace(TaskOccurrenceCompletion.Namespace),
    )
    if (keysToRemove.isNotEmpty()) {
        sideStore.removeMatching(TaskOccurrenceCompletion.Namespace) { it in keysToRemove }
    }
}

internal suspend fun removeTaskOccurrenceCompletions(
    sideStore: SharedSideStore,
    masterId: String,
) {
    val prefix = masterId + RECURRENCE_OCCURRENCE_SEPARATOR
    sideStore.removeMatching(TaskOccurrenceCompletion.Namespace) { it.startsWith(prefix) }
}

internal fun applyTaskOccurrenceCompletions(
    tasks: List<CalendarEvent>,
    completions: Map<String, String>,
): List<CalendarEvent> = tasks.map { task ->
    if (task.isTask != 1 || !task.isRecurrenceOccurrence()) return@map task

    val storedCompletion = completions[task.id]?.toLongOrNull()
    val legacyCompletion = task.completedAtMs?.takeIf { completedAtMs ->
        val zoneId = runCatching { ZoneId.of(task.timeZone) }.getOrDefault(ZoneId.systemDefault())
        Instant.ofEpochMilli(completedAtMs).atZone(zoneId).toLocalDate() ==
            Instant.ofEpochMilli(task.startTimeMs).atZone(zoneId).toLocalDate()
    }
    val completedAtMs = storedCompletion ?: legacyCompletion
    task.copy(
        isCompleted = if (completedAtMs == null) 0 else 1,
        completedAtMs = completedAtMs,
    )
}

internal fun completedRecurringTaskOccurrences(
    tasks: List<CalendarEvent>,
    completions: Map<String, String>,
): List<CalendarEvent> {
    val recurringTasks = tasks
        .filter { it.isTask == 1 && !it.rrule.isNullOrBlank() }
        .associateBy { it.id }
    val completedMasters = tasks.filter { it.id !in recurringTasks || it.isCompleted == 1 }
    val completedOccurrences = completions.mapNotNull { (occurrenceId, completedAtValue) ->
        val masterId = occurrenceId.substringBefore(RECURRENCE_OCCURRENCE_SEPARATOR)
        val master = recurringTasks[masterId] ?: return@mapNotNull null
        val occurrenceStartMs = occurrenceId
            .substringAfter(RECURRENCE_OCCURRENCE_SEPARATOR, "")
            .toLongOrNull()
            ?: return@mapNotNull null
        val completedAtMs = completedAtValue.toLongOrNull() ?: return@mapNotNull null
        master.copy(
            id = occurrenceId,
            startTimeMs = occurrenceStartMs,
            endTimeMs = occurrenceStartMs + (master.endTimeMs - master.startTimeMs).coerceAtLeast(0L),
            isCompleted = 1,
            completedAtMs = completedAtMs,
        )
    }
    return (completedMasters + completedOccurrences).distinctBy { it.id }
}

internal suspend fun setTaskCompletion(
    dao: CalendarDao,
    sideStore: SharedSideStore,
    taskId: String,
    completed: Boolean,
    nowMs: Long = System.currentTimeMillis(),
): Boolean {
    val masterId = taskId.substringBefore(RECURRENCE_OCCURRENCE_SEPARATOR)
    val master = dao.getEvent(masterId) ?: return false
    if (master.isTask != 1) return false

    val occurrenceStartMs = taskId.substringAfter(RECURRENCE_OCCURRENCE_SEPARATOR, "").toLongOrNull()
    val isRecurringOccurrence = occurrenceStartMs != null && !master.rrule.isNullOrBlank()
    if (isRecurringOccurrence) {
        if (completed) {
            sideStore.write(TaskOccurrenceCompletion.Namespace, taskId, nowMs.toString())
        } else {
            sideStore.remove(TaskOccurrenceCompletion.Namespace, taskId)
        }
        dao.updateTaskCompletion(masterId, isCompleted = 0, completedAtMs = null, updatedAtMs = nowMs)
    } else {
        dao.updateTaskCompletion(
            masterId,
            isCompleted = if (completed) 1 else 0,
            completedAtMs = if (completed) nowMs else null,
            updatedAtMs = nowMs,
        )
    }
    return true
}
