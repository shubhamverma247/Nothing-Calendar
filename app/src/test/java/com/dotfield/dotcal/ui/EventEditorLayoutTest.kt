package com.dotfield.dotcal.ui

import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import org.junit.Assert.assertEquals
import org.junit.Test

class EventEditorLayoutTest {
    @Test
    fun addEventKeepsSchedulingFieldsTogetherAboveOptionalDetails() {
        assertEquals(
            listOf(
                EventEditorCoreField.Starts,
                EventEditorCoreField.Ends,
                EventEditorCoreField.AllDay,
                EventEditorCoreField.Repeat,
            ),
            eventEditorCoreFields(canChooseRecurrenceScope = false),
        )
    }

    @Test
    fun recurringEditKeepsApplyScopeInsideSchedulingGroup() {
        assertEquals(
            listOf(
                EventEditorCoreField.Starts,
                EventEditorCoreField.Ends,
                EventEditorCoreField.AllDay,
                EventEditorCoreField.Repeat,
                EventEditorCoreField.ApplyTo,
            ),
            eventEditorCoreFields(canChooseRecurrenceScope = true),
        )
    }

    @Test
    fun eventTitleRequestsWordCapitalizationAndNextImeAction() {
        val options = eventTitleKeyboardOptions()

        assertEquals(KeyboardCapitalization.Words, options.capitalization)
        assertEquals(ImeAction.Next, options.imeAction)
    }
}
