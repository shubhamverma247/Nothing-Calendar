package com.dotfield.dotcal.data.ics

import org.junit.Assert.assertEquals
import org.junit.Test

class IcsParserTest {
    @Test
    fun timedEventUsesDurationWhenDtEndIsMissing() {
        val item = IcsParser.parse(
            """
            BEGIN:VCALENDAR
            BEGIN:VEVENT
            UID:half-hour-meeting
            SUMMARY:Half-hour meeting
            DTSTART:20261112T090000Z
            DURATION:PT30M
            END:VEVENT
            END:VCALENDAR
            """.trimIndent(),
        ).single()

        assertEquals(30L * 60L * 1000L, item.endTimeMs - item.startTimeMs)
    }
}
