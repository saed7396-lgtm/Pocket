package com.mikazuki.pocketfamiliar.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FamiliarFormModeTest {
    @Test
    fun automaticModeUsesLocalDaytimeWindow() {
        assertTrue(FamiliarFormMode.isNight("auto", 0))
        assertTrue(FamiliarFormMode.isNight("auto", 5))
        assertFalse(FamiliarFormMode.isNight("auto", 6))
        assertFalse(FamiliarFormMode.isNight("auto", 12))
        assertFalse(FamiliarFormMode.isNight("auto", 17))
        assertTrue(FamiliarFormMode.isNight("auto", 18))
        assertTrue(FamiliarFormMode.isNight("auto", 23))
    }

    @Test
    fun manualOverridesIgnoreTheClock() {
        assertFalse(FamiliarFormMode.isNight("day", 23))
        assertFalse(FamiliarFormMode.isNight("day", 2))
        assertTrue(FamiliarFormMode.isNight("night", 12))
        assertTrue(FamiliarFormMode.isNight("night", 6))
    }

    @Test
    fun unknownModeSafelyFallsBackToAutomatic() {
        assertTrue(FamiliarFormMode.isNight("invalid", 3))
        assertFalse(FamiliarFormMode.isNight("invalid", 15))
    }
}
