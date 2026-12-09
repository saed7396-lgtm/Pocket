package com.mikazuki.pocketfamiliar.data

import android.content.Context
import com.mikazuki.pocketfamiliar.model.PetRegistry
import com.mikazuki.pocketfamiliar.model.PetSettings
import com.mikazuki.pocketfamiliar.story.data.StoryProgressRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject

/**
 * Portable backup file for gameplay, settings, discoveries and story progress.
 * The user can place the JSON file in Google Drive or another provider through
 * Android's document picker. This is manual cloud-file backup, not live sync.
 */
class PocketBackupRepository(private val context: Context) {
    private val preferenceFiles = listOf(
        "familiar_progress",
        "familiar_gameplay",
        "familiar_memories",
        "custom_familiar",
        "seraphi_progress",
    )

    fun createBackup(): String {
        val root = JSONObject()
            .put("format", "pocket-familiar-backup")
            .put("version", 2)
            .put("createdAt", System.currentTimeMillis())
        val stores = JSONObject()
        preferenceFiles.forEach { name ->
            val values = JSONObject()
            context.getSharedPreferences(name, Context.MODE_PRIVATE).all.forEach { (key, value) ->
                when (value) {
                    is String -> values.put(key, value)
                    is Int -> values.put(key, value)
                    is Long -> values.put(key, value)
                    is Float -> values.put(key, value.toDouble())
                    is Boolean -> values.put(key, value)
                    is Set<*> -> values.put(key, JSONArray(value.filterIsInstance<String>()))
                }
            }
            stores.put(name, values)
        }
        root.put("stores", stores)

        val settings = runBlocking(Dispatchers.IO) { PetSettingsRepository(context).settingsFlow.first() }
        root.put("settings", JSONObject()
            .put("petSize", settings.petSize.toDouble())
            .put("movementSpeed", settings.movementSpeed.toDouble())
            .put("animationSpeed", settings.animationSpeed.toDouble())
            .put("sleepEnabled", settings.sleepEnabled)
            .put("autoStartOnBoot", settings.autoStartOnBoot)
            .put("selectedPetId", settings.selectedPetId)
            .put("useFamiliarForm", settings.useFamiliarForm)
            .put("formMode", settings.formMode)
            .put("selectedThemeId", settings.selectedThemeId)
            .put("debugThemeIds", JSONArray(settings.debugThemeIds))
            .put("cleanMode", settings.cleanMode)
            .put("gyroscopeEnabled", settings.gyroscopeEnabled)
            .put("keyboardClimbingLoopEnabled", settings.keyboardClimbingLoopEnabled)
            .put("surpriseVisitorsEnabled", settings.surpriseVisitorsEnabled)
            .put("topRestingEnabled", settings.topRestingEnabled)
            .put("visitorSizeMultiplier", settings.visitorSizeMultiplier.toDouble())
            .put("visitorIntervalSeconds", settings.visitorIntervalSeconds.toDouble()))

        val story = runBlocking(Dispatchers.IO) { StoryProgressRepository(context).progressFlow.first() }
        root.put("story", JSONObject()
            .put("completedEpisodes", JSONArray(story.completedEpisodeIds))
            .put("memoryFragments", JSONArray(story.memoryFragmentIds)))

        return root.toString(2)
    }

    fun restoreBackup(json: String): Int {
        val root = JSONObject(json)
        require(root.optString("format") == "pocket-familiar-backup") { "This is not a Pocket Familiar backup." }
        require(root.optInt("version") in 1..2) { "This backup version is not supported." }
        val stores = root.getJSONObject("stores")
        var restored = 0
        preferenceFiles.forEach { name ->
            val values = stores.optJSONObject(name) ?: return@forEach
            val editor = context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear()
            val keys = values.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                when (val value = values.get(key)) {
                    is String -> editor.putString(key, value)
                    is Int -> editor.putInt(key, value)
                    is Long -> editor.putLong(key, value)
                    is Boolean -> editor.putBoolean(key, value)
                    is Number -> editor.putFloat(key, value.toFloat())
                    is JSONArray -> editor.putStringSet(key, value.toStringSet())
                }
            }
            editor.apply()
            restored++
        }

        root.optJSONObject("settings")?.let { value ->
            val settings = PetSettings(
                petSize = value.optDouble("petSize", 1.0).toFloat(),
                movementSpeed = value.optDouble("movementSpeed", 80.0).toFloat().coerceIn(30f, 200f),
                animationSpeed = value.optDouble("animationSpeed", 1.0).toFloat().coerceIn(0.1f, 2.0f),
                sleepEnabled = value.optBoolean("sleepEnabled", true),
                autoStartOnBoot = value.optBoolean("autoStartOnBoot", false),
                selectedPetId = value.optString("selectedPetId", "familiar").let { if (it == "default") "familiar" else it },
                useFamiliarForm = value.optBoolean("useFamiliarForm", false),
                formMode = value.optString("formMode", "auto").takeIf { it in setOf("auto", "day", "night") } ?: "auto",
                selectedThemeId = value.optString("selectedThemeId", PetSettings().selectedThemeId),
                debugThemeIds = value.optJSONArray("debugThemeIds")?.toStringSet() ?: emptySet(),
                cleanMode = value.optBoolean("cleanMode", true),
                gyroscopeEnabled = value.optBoolean("gyroscopeEnabled", false),
                keyboardClimbingLoopEnabled = value.optBoolean("keyboardClimbingLoopEnabled", true),
                surpriseVisitorsEnabled = value.optBoolean("surpriseVisitorsEnabled", true),
                topRestingEnabled = value.optBoolean("topRestingEnabled", true),
                visitorSizeMultiplier = value.optDouble("visitorSizeMultiplier", 1.0).toFloat().coerceIn(0.5f, 2f),
                visitorIntervalSeconds = value.optDouble("visitorIntervalSeconds", 60.0).toFloat().coerceIn(15f, 300f),
            )
            runBlocking(Dispatchers.IO) { PetSettingsRepository(context).restoreSettings(settings) }
            restored++
        }

        root.optJSONObject("story")?.let { value ->
            val episodes = value.optJSONArray("completedEpisodes")?.toStringSet() ?: emptySet()
            val memories = value.optJSONArray("memoryFragments")?.toStringSet() ?: emptySet()
            runBlocking(Dispatchers.IO) { StoryProgressRepository(context).restoreProgress(episodes, memories) }
            restored++
        }
        // Rebuild runtime-only profile and unlock caches from the restored preferences.
        PetRegistry.initializeCustomProfile(context)
        return restored
    }

    private fun JSONArray.toStringSet(): Set<String> = buildSet {
        for (index in 0 until length()) add(optString(index))
    }
}
