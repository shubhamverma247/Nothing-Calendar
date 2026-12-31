package com.dotfield.dotcal.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dotfield.dotcal.R
import java.time.LocalDate
import java.time.LocalTime

internal fun validEventPickerDate(millis: Long?, minDate: LocalDate?): LocalDate? =
    millis?.let(::datePickerDateFromMillis)?.takeIf { minDate == null || it >= minDate }

internal fun eventPickerSelection(
    date: LocalDate,
    time: LocalTime,
    pickedDate: LocalDate? = null,
    pickedTime: LocalTime? = null,
): Pair<LocalDate, LocalTime> = (pickedDate ?: date) to (pickedTime ?: time)

/** The editor opts into this picker; other wheel-picker workflows keep their existing behavior. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EventDateTimeInputDialog(
    title: String,
    selectedDate: LocalDate,
    selectedTime: LocalTime,
    minDate: LocalDate?,
    timeOnly: Boolean,
    palette: DotCalPalette,
    onDismiss: () -> Unit,
    onSelected: (LocalDate, LocalTime) -> Unit,
) {
    if (timeOnly) {
        EventClockDialog(title, selectedTime, palette, onDismiss) { time ->
            val selection = eventPickerSelection(selectedDate, selectedTime, pickedTime = time)
            onSelected(selection.first, selection.second)
        }
        return
    }
    val initialDate = maxOf(selectedDate, minDate ?: selectedDate)
    val selectableDates = remember(minDate) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = validEventPickerDate(utcTimeMillis, minDate) != null
            override fun isSelectableYear(year: Int) = minDate == null || year >= minDate.year
        }
    }
    val dateState = rememberDatePickerState(
        initialSelectedDateMillis = initialDate.toDatePickerUtcMillis(),
        initialDisplayedMonthMillis = initialDate.toDatePickerUtcMillis(),
        yearRange = minOf(1900, initialDate.year)..maxOf(2200, initialDate.year),
        selectableDates = selectableDates,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        colors = DatePickerDefaults.colors(containerColor = palette.dialogSurface),
        confirmButton = {
            TextButton(
                enabled = validEventPickerDate(dateState.selectedDateMillis, minDate) != null,
                onClick = {
                    validEventPickerDate(dateState.selectedDateMillis, minDate)?.let {
                        val selection = eventPickerSelection(selectedDate, selectedTime, pickedDate = it)
                        onSelected(selection.first, selection.second)
                    }
                },
            ) { Text(stringResource(R.string.action_ok), color = palette.accent) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel), color = palette.secondaryText) }
        },
    ) {
            DatePicker(
                state = dateState,
                title = { Text(title, Modifier.padding(horizontal = 24.dp, vertical = 12.dp), color = palette.primaryText, fontFamily = LocalHeadingFont.current) },
                showModeToggle = true,
                colors = DatePickerDefaults.colors(
                    containerColor = palette.dialogSurface,
                    titleContentColor = palette.primaryText,
                    headlineContentColor = palette.primaryText,
                    weekdayContentColor = palette.secondaryText,
                    subheadContentColor = palette.primaryText,
                    navigationContentColor = palette.primaryText,
                    dayContentColor = palette.primaryText,
                    yearContentColor = palette.primaryText,
                    currentYearContentColor = palette.accent,
                    selectedYearContainerColor = palette.accent,
                    selectedYearContentColor = palette.onAccent,
                    selectedDayContainerColor = palette.accent,
                    selectedDayContentColor = palette.onAccent,
                    todayContentColor = palette.accent,
                    todayDateBorderColor = palette.accent,
                ),
            )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventClockDialog(
    title: String,
    selectedTime: LocalTime,
    palette: DotCalPalette,
    onDismiss: () -> Unit,
    onSelected: (LocalTime) -> Unit,
) {
    // The editor explicitly offers a 12-hour clock with AM/PM; row formatting keeps the user's preference.
    val state = rememberTimePickerState(selectedTime.hour, selectedTime.minute, is24Hour = false)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.dialogSurface,
        titleContentColor = palette.primaryText,
        title = { Text(title, fontFamily = LocalHeadingFont.current) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally) {
                TimePicker(
                    state = state,
                    layoutType = TimePickerLayoutType.Vertical,
                    colors = TimePickerDefaults.colors(
                        containerColor = palette.dialogSurface,
                        clockDialColor = palette.line.copy(alpha = 0.25f),
                        selectorColor = palette.accent,
                        clockDialSelectedContentColor = palette.onAccent,
                        clockDialUnselectedContentColor = palette.primaryText,
                        periodSelectorBorderColor = palette.line,
                        periodSelectorSelectedContainerColor = palette.accent.copy(alpha = 0.12f),
                        periodSelectorUnselectedContainerColor = palette.dialogSurface,
                        periodSelectorSelectedContentColor = palette.accent,
                        periodSelectorUnselectedContentColor = palette.secondaryText,
                        timeSelectorSelectedContainerColor = palette.accent.copy(alpha = 0.12f),
                        timeSelectorUnselectedContainerColor = palette.line.copy(alpha = 0.25f),
                        timeSelectorSelectedContentColor = palette.accent,
                        timeSelectorUnselectedContentColor = palette.primaryText,
                    ),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSelected(LocalTime.of(state.hour, state.minute)) }) {
                Text(stringResource(R.string.action_ok), color = palette.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = palette.secondaryText)
            }
        },
    )
}
