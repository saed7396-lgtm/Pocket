package com.mikazuki.pocketfamiliar.data

import android.content.Context
import android.content.SharedPreferences
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PocketBackupRepositoryInstrumentedTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun backupExportAndRestoreRoundTripRetainedStoreValues() {
        val preferences = context.getSharedPreferences("familiar_progress", Context.MODE_PRIVATE)
        val key = "instrumented_backup_round_trip"
        val previous = preferences.all[key]
        try {
            preferences.edit().putInt(key, 41).commit()
            val repository = PocketBackupRepository(context)
            val backup = repository.createBackup()
            assertTrue(backup.contains("pocket-familiar-backup"))

            preferences.edit().putInt(key, 0).commit()
            assertTrue(repository.restoreBackup(backup) > 0)
            assertEquals(41, preferences.getInt(key, -1))
        } finally {
            restoreValue(preferences, key, previous)
        }
    }

    @Test
    fun hapticPreferenceSurvivesBackupRestore() = runBlocking {
        val settings = PetSettingsRepository(context)
        val original = settings.settingsFlow.first()
        try {
            settings.setHapticFeedbackEnabled(false)
            val repository = PocketBackupRepository(context)
            val backup = repository.createBackup()
            settings.setHapticFeedbackEnabled(true)
            repository.restoreBackup(backup)
            assertFalse(settings.settingsFlow.first().hapticFeedbackEnabled)
        } finally {
            settings.restoreSettings(original)
        }
    }

    @Test
    fun malformedStoreAndUnsupportedVersionDoNotMutateExistingData() {
        val preferences = context.getSharedPreferences("familiar_progress", Context.MODE_PRIVATE)
        val key = "instrumented_backup_invalid_input"
        val previous = preferences.all[key]
        try {
            preferences.edit().putInt(key, 73).commit()
            val repository = PocketBackupRepository(context)
            val malformed = """{"format":"pocket-familiar-backup","version":2,"stores":{"familiar_progress":{"bad":{"nested":true}}}}"""
            try {
                repository.restoreBackup(malformed)
                throw AssertionError("Malformed backup should be rejected")
            } catch (_: IllegalArgumentException) {
                // Validation must fail before any store is changed.
            }
            assertEquals(73, preferences.getInt(key, -1))

            val outdated = """{"format":"pocket-familiar-backup","version":99,"stores":{}}"""
            try {
                repository.restoreBackup(outdated)
                throw AssertionError("Unsupported backup version should be rejected")
            } catch (_: IllegalArgumentException) {
                // Unsupported versions must be rejected before storage mutation.
            }
            assertEquals(73, preferences.getInt(key, -1))
        } finally {
            restoreValue(preferences, key, previous)
        }
    }

    private fun restoreValue(preferences: SharedPreferences, key: String, previous: Any?) {
        val editor = preferences.edit()
        when (previous) {
            null -> editor.remove(key)
            is String -> editor.putString(key, previous)
            is Int -> editor.putInt(key, previous)
            is Long -> editor.putLong(key, previous)
            is Float -> editor.putFloat(key, previous)
            is Boolean -> editor.putBoolean(key, previous)
            else -> editor.remove(key)
        }
        editor.commit()
    }
}
