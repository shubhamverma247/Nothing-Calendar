package com.dotfield.dotcal.data.kits

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class LinkedEventKitPlannerTest {

    @Test
    fun previewBuildsPreparationAnchorAndFollowUpAroundAnchor() {
        val anchorStart = Instant.parse("2026-12-10T09:00:00Z").toEpochMilli()

        val preview = LinkedEventKitPlanner.preview(
            template = LinkedEventKitTemplates.meeting,
            anchorTitle = "Product review",
            anchorStartMs = anchorStart,
        )!!

        assertEquals(listOf(LinkedKitRole.Preparation, LinkedKitRole.Anchor, LinkedKitRole.FollowUp), preview.items.map { it.role })
        assertEquals("Product review", preview.items.single { it.role == LinkedKitRole.Anchor }.title)
        assertEquals(anchorStart - Duration.ofDays(1).toMillis(), preview.items.first().startTimeMs)
        assertEquals(anchorStart + Duration.ofHours(2).toMillis(), preview.items.last().startTimeMs)
        assertTrue(preview.items.first().isTask)
        assertTrue(!preview.items.single { it.role == LinkedKitRole.Anchor }.isTask)
    }

    @Test
    fun previewRejectsBlankTitleInvalidDurationAndOverflow() {
        assertNull(LinkedEventKitPlanner.preview(LinkedEventKitTemplates.meeting, " ", 1_000L))
        assertNull(
            LinkedEventKitPlanner.preview(
                LinkedEventKitTemplates.meeting.copy(anchorDurationMinutes = 0),
                "Meeting",
                1_000L,
            ),
        )
        assertNull(LinkedEventKitPlanner.preview(LinkedEventKitTemplates.meeting, "Meeting", Long.MIN_VALUE))
    }

    @Test
    fun rescheduleMovesEveryItemBySameDeltaAndKeepsDurations() {
        val original = LinkedEventKitPlanner.preview(
            LinkedEventKitTemplates.travel,
            "Delhi trip",
            Instant.parse("2026-12-10T09:00:00Z").toEpochMilli(),
        )!!
        val newAnchorStart = Instant.parse("2026-12-12T13:30:00Z").toEpochMilli()

        val moved = LinkedEventKitPlanner.reschedule(original, newAnchorStart)!!

        val delta = newAnchorStart - original.anchorStartMs
        assertEquals(newAnchorStart, moved.anchorStartMs)
        assertEquals(original.items.map { it.startTimeMs + delta }, moved.items.map { it.startTimeMs })
        assertEquals(
            original.items.map { it.endTimeMs - it.startTimeMs },
            moved.items.map { it.endTimeMs - it.startTimeMs },
        )
    }

    @Test
    fun dayOffsetsKeepLocalClockTimeAcrossDst() {
        val zone = ZoneId.of("America/New_York")
        val anchor = LocalDateTime.of(2026, 3, 8, 9, 0).atZone(zone).toInstant().toEpochMilli()

        val preview = LinkedEventKitPlanner.preview(LinkedEventKitTemplates.meeting, "DST review", anchor, zone)!!
        val preparation = Instant.ofEpochMilli(preview.items.first().startTimeMs).atZone(zone)

        assertEquals(LocalDateTime.of(2026, 3, 7, 9, 0), preparation.toLocalDateTime())
    }

    @Test
    fun rescheduleKeepsMemberLocalTimesAcrossDst() {
        val zone = ZoneId.of("America/New_York")
        val originalAnchor = LocalDateTime.of(2026, 3, 7, 9, 0).atZone(zone).toInstant().toEpochMilli()
        val newAnchor = LocalDateTime.of(2026, 3, 9, 9, 0).atZone(zone).toInstant().toEpochMilli()
        val original = LinkedEventKitPlanner.preview(LinkedEventKitTemplates.travel, "Trip", originalAnchor, zone)!!

        val moved = LinkedEventKitPlanner.reschedule(original, newAnchor, zone)!!

        assertEquals(
            original.items.map { Instant.ofEpochMilli(it.startTimeMs).atZone(zone).toLocalTime() },
            moved.items.map { Instant.ofEpochMilli(it.startTimeMs).atZone(zone).toLocalTime() },
        )
    }
}
