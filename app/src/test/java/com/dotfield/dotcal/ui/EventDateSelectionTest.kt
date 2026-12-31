package com.dotfield.dotcal.ui

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.*
import org.junit.Test

class EventDateSelectionTest {
    @Test fun dateSelectionPreservesTime() {
        val date = LocalDate.of(2026, 12, 31)
        val time = LocalTime.of(23, 45)
        assertEquals(date.plusDays(1) to time,
            eventPickerSelection(date, time, pickedDate = date.plusDays(1)))
    }

    @Test fun clockSelectionPreservesDateAndAmPm() {
        val date = LocalDate.of(2026, 12, 31)
        for (hour in listOf(0, 12, 23)) {
            val selected = LocalTime.of(hour, 15)
            assertEquals(date to selected,
                eventPickerSelection(date, LocalTime.NOON, pickedTime = selected))
        }
    }

    @Test fun invalidOrEmptyInputCannotBeConfirmed() {
        assertNull(validEventPickerDate(null, null))
        assertNull(validEventPickerDate(LocalDate.of(2026, 1, 1).toDatePickerUtcMillis(), LocalDate.of(2026, 1, 2)))
    }

    @Test fun minimumDateAndLeapDayRemainCalendarDates() {
        val leapDay = LocalDate.of(2028, 2, 29)
        assertEquals(leapDay, validEventPickerDate(leapDay.toDatePickerUtcMillis(), leapDay))
        assertEquals(leapDay, validEventPickerDate(leapDay.toDatePickerUtcMillis(), null))
    }
}
