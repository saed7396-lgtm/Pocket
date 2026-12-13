package com.mikazuki.pocketfamiliar.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsNormalizationTest {
    private val knownIds = setOf("pet", "pimon", "sonic", "custom_familiar")

    @Test
    fun retainedCharacterIdsRemainValid() {
        assertEquals("sonic", normalizeSelectedPetId("sonic", knownIds))
        assertEquals("custom_familiar", normalizeSelectedPetId("custom_familiar", knownIds))
    }

    @Test
    fun retiredAndUnknownIdsNormalizeToPet() {
        assertEquals("pet", normalizeSelectedPetId("emi", knownIds))
        assertEquals("pet", normalizeSelectedPetId("blue_haired_girl", knownIds))
        assertEquals("pet", normalizeSelectedPetId("not_a_character", knownIds))
        assertEquals("pet", normalizeSelectedPetId("default", knownIds))
    }
}
