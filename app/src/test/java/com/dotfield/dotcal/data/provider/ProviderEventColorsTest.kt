package com.dotfield.dotcal.data.provider

import org.junit.Assert.*
import org.junit.Test

class ProviderEventColorsTest {
    private val colors = listOf(ProviderEventColor("blue", "#1234AB"))

    @Test fun untouchedEditorColorDoesNotWriteStaleSnapshot() {
        assertFalse(shouldWriteProviderColor(true, false, "#778899", "#778899"))
        assertFalse(shouldWriteProviderColor(true, false, "#778899", "#1234AB"))
    }

    @Test fun explicitColorChoiceAndNewEventsWriteColor() {
        assertTrue(shouldWriteProviderColor(true, true, null, "#1234AB"))
        assertTrue(shouldWriteProviderColor(false, false, "#778899", null))
        assertTrue(shouldWriteProviderColor(true, null, "#1234AB", "#778899"))
        assertFalse(shouldWriteProviderColor(true, null, "#778899", "#778899"))
    }

    @Test fun inheritedColorGuardHasNoNullBindArguments() {
        val (selection, args) = providerColorGuard(7, ProviderColorSnapshot(null, null))
        assertEquals("calendar_id = ? AND deleted = 0 AND eventColor_index IS NULL AND eventColor IS NULL", selection)
        assertEquals(listOf("7"), args)
    }

    @Test fun explicitColorGuardBindsKeyAndSignedColor() {
        val (selection, args) = providerColorGuard(7, ProviderColorSnapshot("blue", -123))
        assertEquals("calendar_id = ? AND deleted = 0 AND eventColor_index IS ? AND eventColor IS ?", selection)
        assertEquals(listOf("7", "blue", "-123"), args)
    }

    @Test fun unkeyedColorGuardBindsOnlyRawColor() {
        val (selection, args) = providerColorGuard(7, ProviderColorSnapshot(null, -123))
        assertEquals("calendar_id = ? AND deleted = 0 AND eventColor_index IS NULL AND eventColor IS ?", selection)
        assertEquals(listOf("7", "-123"), args)
    }

    @Test fun keyWithoutRawColorBindsOnlyKey() {
        val (selection, args) = providerColorGuard(7, ProviderColorSnapshot("blue", null))
        assertEquals("calendar_id = ? AND deleted = 0 AND eventColor_index IS ? AND eventColor IS NULL", selection)
        assertEquals(listOf("7", "blue"), args)
    }

    @Test fun colorReadBackMustMatchOurKeyAndColorBeforeOfferingUndo() {
        assertTrue(providerColorMatchesRequest("#1234ab", "blue", ProviderColorSnapshot("blue", 0xFF1234AB.toInt())))
        assertFalse(providerColorMatchesRequest("#1234AB", "blue", ProviderColorSnapshot("later", 0xFF1234AB.toInt())))
        assertFalse(providerColorMatchesRequest("#1234AB", "blue", ProviderColorSnapshot("blue", 0xFFABCDEF.toInt())))
        assertFalse(providerColorMatchesRequest("#1234AB", "blue", ProviderColorSnapshot("blue", null)))
    }

    @Test fun defaultReadBackMustStillBeInheritedBeforeOfferingUndo() {
        assertTrue(providerColorMatchesRequest(null, null, ProviderColorSnapshot(null, null)))
        assertFalse(providerColorMatchesRequest(null, null, ProviderColorSnapshot(null, 0xFF1234AB.toInt())))
        assertFalse(providerColorMatchesRequest(null, null, ProviderColorSnapshot("later", null)))
    }

    @Test fun supportedColorUsesAccountPaletteKey() {
        assertEquals(ProviderColorWrite.Key("blue"), providerColorWrite("#1234ab", null, colors))
    }

    @Test fun defaultClearsOverrideEvenWhenCurrentColorMatchesCalendar() {
        assertEquals(ProviderColorWrite.Default, providerColorWrite(null, "#1234AB", colors))
    }

    @Test fun unchangedColorPreservesExistingKeyAndInheritance() {
        assertEquals(ProviderColorWrite.Keep, providerColorWrite("#ABCDEF", "#abcdef", emptyList()))
    }

    @Test fun unsupportedCustomColorIsRejectedInsteadOfSilentlyMapped() {
        assertEquals(ProviderColorWrite.Unsupported, providerColorWrite("#FFFFFF", null, colors))
        assertEquals(ProviderColorWrite.Unsupported, providerColorWrite("#1234AB", null, emptyList()))
    }

    @Test fun changingCalendarColorInvalidatesInheritedEventVersion() {
        assertNotEquals(providerColorSyncVersion(42, null, "#123456"), providerColorSyncVersion(42, null, "#ABCDEF"))
    }

    @Test fun calendarColorDoesNotChangeExplicitEventVersion() {
        assertEquals(providerColorSyncVersion(42, "#112233", "#123456"), providerColorSyncVersion(42, "#112233", "#ABCDEF"))
    }
}
