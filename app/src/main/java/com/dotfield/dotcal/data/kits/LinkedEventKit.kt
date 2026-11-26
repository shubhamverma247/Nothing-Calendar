package com.dotfield.dotcal.data.kits

import java.util.UUID
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

enum class LinkedKitRole { Preparation, Anchor, FollowUp }

data class LinkedEventKitTemplate(
    val id: String,
    val name: String,
    val preparationTitle: String,
    val followUpTitle: String,
    val preparationLeadMinutes: Int,
    val followUpDelayMinutes: Int,
    val anchorDurationMinutes: Int,
)

data class LinkedKitItemDraft(
    val id: String,
    val role: LinkedKitRole,
    val title: String,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val isTask: Boolean,
)

data class LinkedEventKitPreview(
    val templateId: String,
    val templateName: String,
    val anchorStartMs: Long,
    val items: List<LinkedKitItemDraft>,
)

data class LinkedEventKitInstance(
    val templateId: String,
    val anchorId: String,
    val preparationId: String,
    val followUpId: String,
) {
    val eventIds: List<String> get() = listOf(preparationId, anchorId, followUpId)

    fun encode(): String = listOf(templateId, anchorId, preparationId, followUpId).joinToString("|")

    companion object {
        const val Namespace = "linked_event_kits"

        fun parse(value: String): LinkedEventKitInstance? {
            val parts = value.split('|')
            if (parts.size != 4 || parts.any(String::isBlank)) return null
            return LinkedEventKitInstance(parts[0], parts[1], parts[2], parts[3])
        }
    }
}

object LinkedEventKitTemplates {
    val meeting = LinkedEventKitTemplate(
        id = "meeting",
        name = "Meeting kit",
        preparationTitle = "Prepare meeting agenda",
        followUpTitle = "Send meeting notes",
        preparationLeadMinutes = 24 * 60,
        followUpDelayMinutes = 60,
        anchorDurationMinutes = 60,
    )
    val travel = LinkedEventKitTemplate(
        id = "travel",
        name = "Travel kit",
        preparationTitle = "Pack for trip",
        followUpTitle = "Review trip expenses",
        preparationLeadMinutes = 24 * 60,
        followUpDelayMinutes = 24 * 60,
        anchorDurationMinutes = 4 * 60,
    )
    val deadline = LinkedEventKitTemplate(
        id = "deadline",
        name = "Deadline kit",
        preparationTitle = "Review final draft",
        followUpTitle = "Archive completed work",
        preparationLeadMinutes = 24 * 60,
        followUpDelayMinutes = 24 * 60,
        anchorDurationMinutes = 60,
    )
    val all = listOf(meeting, travel, deadline)
}

object LinkedEventKitPlanner {
    private const val TASK_DURATION_MS = 30 * 60_000L

    fun preview(
        template: LinkedEventKitTemplate,
        anchorTitle: String,
        anchorStartMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): LinkedEventKitPreview? {
        val cleanTitle = anchorTitle.trim()
        if (cleanTitle.isEmpty() || template.anchorDurationMinutes <= 0 ||
            template.preparationLeadMinutes < 0 || template.followUpDelayMinutes < 0
        ) return null
        val durationMs = template.anchorDurationMinutes.toLong() * 60_000L
        val preparationStart = shiftTemplateMinutes(anchorStartMs, -template.preparationLeadMinutes.toLong(), zoneId) ?: return null
        val anchorEnd = anchorStartMs.safePlus(durationMs) ?: return null
        val followUpStart = shiftTemplateMinutes(anchorEnd, template.followUpDelayMinutes.toLong(), zoneId) ?: return null
        val preparationEnd = preparationStart.safePlus(TASK_DURATION_MS) ?: return null
        val followUpEnd = followUpStart.safePlus(TASK_DURATION_MS) ?: return null
        return LinkedEventKitPreview(
            templateId = template.id,
            templateName = template.name,
            anchorStartMs = anchorStartMs,
            items = listOf(
                draft(LinkedKitRole.Preparation, template.preparationTitle, preparationStart, preparationEnd, true),
                draft(LinkedKitRole.Anchor, cleanTitle, anchorStartMs, anchorEnd, false),
                draft(LinkedKitRole.FollowUp, template.followUpTitle, followUpStart, followUpEnd, true),
            ),
        )
    }

    fun reschedule(
        preview: LinkedEventKitPreview,
        newAnchorStartMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): LinkedEventKitPreview? {
        val oldAnchor = Instant.ofEpochMilli(preview.anchorStartMs).atZone(zoneId)
        val newAnchor = Instant.ofEpochMilli(newAnchorStartMs).atZone(zoneId)
        val dayDelta = ChronoUnit.DAYS.between(oldAnchor.toLocalDate(), newAnchor.toLocalDate())
        val minuteDelta = ChronoUnit.MINUTES.between(oldAnchor.toLocalTime(), newAnchor.toLocalTime())
        val moved = preview.items.map { item ->
            val start = Instant.ofEpochMilli(item.startTimeMs).atZone(zoneId).plusDays(dayDelta).plusMinutes(minuteDelta)
            val end = Instant.ofEpochMilli(item.endTimeMs).atZone(zoneId).plusDays(dayDelta).plusMinutes(minuteDelta)
            item.copy(
                startTimeMs = start.toInstant().toEpochMilli(),
                endTimeMs = end.toInstant().toEpochMilli(),
            )
        }
        return preview.copy(anchorStartMs = newAnchorStartMs, items = moved)
    }

    private fun shiftTemplateMinutes(value: Long, minutes: Long, zoneId: ZoneId): Long? = runCatching {
        val zoned = Instant.ofEpochMilli(value).atZone(zoneId)
        val shifted = if (minutes % (24 * 60) == 0L) zoned.plusDays(minutes / (24 * 60)) else zoned.plusMinutes(minutes)
        shifted.toInstant().toEpochMilli()
    }.getOrNull()

    private fun draft(role: LinkedKitRole, title: String, start: Long, end: Long, isTask: Boolean) =
        LinkedKitItemDraft(UUID.randomUUID().toString(), role, title, start, end, isTask)

    private fun Long.safePlus(value: Long): Long? =
        if (value > 0 && this > Long.MAX_VALUE - value || value < 0 && this < Long.MIN_VALUE - value) null else this + value

    private fun Long.safeMinus(value: Long): Long? =
        if (value == Long.MIN_VALUE) null else safePlus(-value)
}
