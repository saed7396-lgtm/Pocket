package com.mikazuki.pocketfamiliar.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mikazuki.pocketfamiliar.model.FamiliarThemeCatalog
import com.mikazuki.pocketfamiliar.model.PetRegistry
import com.mikazuki.pocketfamiliar.model.PetSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pet_settings")

internal fun normalizeSelectedPetId(value: String, knownIds: Set<String>): String {
    val removedIds = setOf(
        "default", "familiar", "emi", "kaelani", "mira", "seraphi_astrea",
        "seraphi_ascended", "seraphi_restored_human", "reincarnated_wolf",
        "kenney_owl", "kenney_rabbit", "kenney_frog", "moonwing",
        "shinobu_kocho", "shinobu_oshino",
    )
    val candidate = if (value in removedIds) "pet" else value
    return candidate.takeIf { it in knownIds } ?: "pet"
}

/** Single source of truth for user-controlled settings, backed by DataStore. */
class PetSettingsRepository(private val context: Context) {

    private object Keys {
        val PET_SIZE = floatPreferencesKey("pet_size")
        val MOVEMENT_SPEED = floatPreferencesKey("movement_speed")
        val ANIMATION_SPEED = floatPreferencesKey("animation_speed")
        val SLEEP_ENABLED = booleanPreferencesKey("sleep_enabled")
        val AUTO_START = booleanPreferencesKey("auto_start_on_boot")
        val HAPTIC_FEEDBACK_ENABLED = booleanPreferencesKey("haptic_feedback_enabled")
        val SELECTED_PET_ID = stringPreferencesKey("selected_pet_id")
        val CLEAN_MODE = booleanPreferencesKey("clean_mode")
        val SELECTED_THEME_ID = stringPreferencesKey("selected_theme_id")
        val DEBUG_THEME_IDS = stringSetPreferencesKey("debug_theme_ids")
        val GYROSCOPE_ENABLED = booleanPreferencesKey("gyroscope_enabled")
        val KEYBOARD_CLIMBING_LOOP_ENABLED = booleanPreferencesKey("keyboard_climbing_loop_enabled")
        val SURPRISE_VISITORS_ENABLED = booleanPreferencesKey("surprise_visitors_enabled")
        val TOP_RESTING_ENABLED = booleanPreferencesKey("top_resting_enabled")
        val VISITOR_SIZE_MULTIPLIER = floatPreferencesKey("visitor_size_multiplier")
        val VISITOR_INTERVAL_SECONDS = floatPreferencesKey("visitor_interval_seconds")
        val GALLERY_PLAYBACK_SPEED = floatPreferencesKey("gallery_playback_speed")
        val BUTTON_SCALE = floatPreferencesKey("button_scale")
    }

    val settingsFlow: Flow<PetSettings> = context.dataStore.data.map { prefs ->
        PetSettings(
            petSize = (prefs[Keys.PET_SIZE] ?: 1.0f).coerceIn(0.5f, 2.0f),
            movementSpeed = (prefs[Keys.MOVEMENT_SPEED] ?: 80f).coerceIn(30f, 200f),
            animationSpeed = (prefs[Keys.ANIMATION_SPEED] ?: 1.0f).coerceIn(0.1f, 2.0f),
            sleepEnabled = prefs[Keys.SLEEP_ENABLED] ?: true,
            autoStartOnBoot = prefs[Keys.AUTO_START] ?: false,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK_ENABLED] ?: true,
            selectedPetId = normalizePetId(prefs[Keys.SELECTED_PET_ID] ?: "pet"),
            cleanMode = prefs[Keys.CLEAN_MODE] ?: true,
            selectedThemeId = prefs[Keys.SELECTED_THEME_ID] ?: FamiliarThemeCatalog.DEFAULT_THEME_ID,
            debugThemeIds = prefs[Keys.DEBUG_THEME_IDS]?.toSet() ?: emptySet(),
            gyroscopeEnabled = prefs[Keys.GYROSCOPE_ENABLED] ?: false,
            keyboardClimbingLoopEnabled = prefs[Keys.KEYBOARD_CLIMBING_LOOP_ENABLED] ?: true,
            surpriseVisitorsEnabled = prefs[Keys.SURPRISE_VISITORS_ENABLED] ?: true,
            topRestingEnabled = prefs[Keys.TOP_RESTING_ENABLED] ?: true,
            visitorSizeMultiplier = (prefs[Keys.VISITOR_SIZE_MULTIPLIER] ?: 1.0f).coerceIn(0.5f, 2f),
            visitorIntervalSeconds = (prefs[Keys.VISITOR_INTERVAL_SECONDS] ?: 60f).coerceIn(15f, 300f),
            galleryPlaybackSpeed = (prefs[Keys.GALLERY_PLAYBACK_SPEED] ?: 1.0f).coerceIn(0.5f, 2.0f),
            buttonScale = (prefs[Keys.BUTTON_SCALE] ?: 1.0f).coerceIn(0.85f, 1.25f),
        )
    }

    private fun normalizePetId(value: String): String =
        normalizeSelectedPetId(value, PetRegistry.all.map { it.id }.toSet())

    suspend fun setPetSize(value: Float) = context.dataStore.edit { it[Keys.PET_SIZE] = value.coerceIn(0.5f, 2.0f) }
    suspend fun setMovementSpeed(value: Float) = context.dataStore.edit { it[Keys.MOVEMENT_SPEED] = value.coerceIn(30f, 200f) }
    suspend fun setAnimationSpeed(value: Float) = context.dataStore.edit { it[Keys.ANIMATION_SPEED] = value.coerceIn(0.1f, 2.0f) }
    suspend fun setSleepEnabled(value: Boolean) = context.dataStore.edit { it[Keys.SLEEP_ENABLED] = value }
    suspend fun setAutoStartOnBoot(value: Boolean) = context.dataStore.edit { it[Keys.AUTO_START] = value }
    suspend fun setHapticFeedbackEnabled(value: Boolean) = context.dataStore.edit { it[Keys.HAPTIC_FEEDBACK_ENABLED] = value }
    suspend fun setSelectedPetId(value: String) = context.dataStore.edit { it[Keys.SELECTED_PET_ID] = normalizePetId(value) }
    suspend fun setCleanMode(value: Boolean) = context.dataStore.edit { it[Keys.CLEAN_MODE] = value }
    suspend fun setSelectedThemeId(value: String) = context.dataStore.edit { it[Keys.SELECTED_THEME_ID] = value }
    suspend fun setGyroscopeEnabled(value: Boolean) = context.dataStore.edit { it[Keys.GYROSCOPE_ENABLED] = value }
    suspend fun setKeyboardClimbingLoopEnabled(value: Boolean) = context.dataStore.edit { it[Keys.KEYBOARD_CLIMBING_LOOP_ENABLED] = value }
    suspend fun setSurpriseVisitorsEnabled(value: Boolean) = context.dataStore.edit { it[Keys.SURPRISE_VISITORS_ENABLED] = value }
    suspend fun setTopRestingEnabled(value: Boolean) = context.dataStore.edit { it[Keys.TOP_RESTING_ENABLED] = value }
    suspend fun setVisitorSizeMultiplier(value: Float) = context.dataStore.edit { it[Keys.VISITOR_SIZE_MULTIPLIER] = value.coerceIn(0.5f, 2f) }
    suspend fun setVisitorIntervalSeconds(value: Float) = context.dataStore.edit { it[Keys.VISITOR_INTERVAL_SECONDS] = value.coerceIn(15f, 300f) }
    suspend fun setGalleryPlaybackSpeed(value: Float) = context.dataStore.edit { it[Keys.GALLERY_PLAYBACK_SPEED] = value.coerceIn(0.5f, 2.0f) }
    suspend fun setButtonScale(value: Float) = context.dataStore.edit { it[Keys.BUTTON_SCALE] = value.coerceIn(0.85f, 1.25f) }

    suspend fun setDebugThemeEnabled(themeId: String, enabled: Boolean) = context.dataStore.edit { prefs ->
        val current = prefs[Keys.DEBUG_THEME_IDS]?.toMutableSet() ?: mutableSetOf()
        if (enabled) current += themeId else current -= themeId
        prefs[Keys.DEBUG_THEME_IDS] = current
    }

    suspend fun clearDebugThemes() = context.dataStore.edit { prefs ->
        prefs[Keys.DEBUG_THEME_IDS] = emptySet()
    }

    suspend fun resetSettings() = context.dataStore.edit { prefs -> prefs.clear() }

    suspend fun restoreSettings(value: PetSettings) = context.dataStore.edit { prefs ->
        prefs[Keys.PET_SIZE] = value.petSize.coerceIn(0.5f, 2.0f)
        prefs[Keys.MOVEMENT_SPEED] = value.movementSpeed.coerceIn(30f, 200f)
        prefs[Keys.ANIMATION_SPEED] = value.animationSpeed.coerceIn(0.1f, 2.0f)
        prefs[Keys.SLEEP_ENABLED] = value.sleepEnabled
        prefs[Keys.AUTO_START] = value.autoStartOnBoot
        prefs[Keys.HAPTIC_FEEDBACK_ENABLED] = value.hapticFeedbackEnabled
        prefs[Keys.SELECTED_PET_ID] = normalizePetId(value.selectedPetId)
        prefs[Keys.CLEAN_MODE] = value.cleanMode
        prefs[Keys.SELECTED_THEME_ID] = value.selectedThemeId
        prefs[Keys.DEBUG_THEME_IDS] = value.debugThemeIds
        prefs[Keys.GYROSCOPE_ENABLED] = value.gyroscopeEnabled
        prefs[Keys.KEYBOARD_CLIMBING_LOOP_ENABLED] = value.keyboardClimbingLoopEnabled
        prefs[Keys.SURPRISE_VISITORS_ENABLED] = value.surpriseVisitorsEnabled
        prefs[Keys.TOP_RESTING_ENABLED] = value.topRestingEnabled
        prefs[Keys.VISITOR_SIZE_MULTIPLIER] = value.visitorSizeMultiplier.coerceIn(0.5f, 2f)
        prefs[Keys.VISITOR_INTERVAL_SECONDS] = value.visitorIntervalSeconds.coerceIn(15f, 300f)
        prefs[Keys.GALLERY_PLAYBACK_SPEED] = value.galleryPlaybackSpeed.coerceIn(0.5f, 2.0f)
        prefs[Keys.BUTTON_SCALE] = value.buttonScale.coerceIn(0.85f, 1.25f)
    }
}
