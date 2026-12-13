package com.mikazuki.pocketfamiliar.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.mikazuki.pocketfamiliar.model.PetRegistry
import com.mikazuki.pocketfamiliar.model.PetSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject

/**
 * Portable backup file for gameplay, settings, progression, discoveries, and custom companion data.
 * The user can place the JSON file in a document provider. This is manual file backup, not live sync.
 */
class PocketBackupRepository(private val context: Context) {
    private val preferenceFiles = listOf(
        "familiar_progress",
        "familiar_gameplay",
        "familiar_memories",
        "custom_familiar",
    )

    private data class PreparedBackup(
        val stores: Map<String, Map<String, Any>>,
        val settings: PetSettings?,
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
            .put("hapticFeedbackEnabled", settings.hapticFeedbackEnabled)
            .put("selectedPetId", settings.selectedPetId)
            .put("cleanMode", settings.cleanMode)
            .put("selectedThemeId", settings.selectedThemeId)
            .put("debugThemeIds", JSONArray(settings.debugThemeIds))
            .put("gyroscopeEnabled", settings.gyroscopeEnabled)
            .put("keyboardClimbingLoopEnabled", settings.keyboardClimbingLoopEnabled)
            .put("surpriseVisitorsEnabled", settings.surpriseVisitorsEnabled)
            .put("topRestingEnabled", settings.topRestingEnabled)
            .put("visitorSizeMultiplier", settings.visitorSizeMultiplier.toDouble())
            .put("visitorIntervalSeconds", settings.visitorIntervalSeconds.toDouble()))

        return root.toString(2)
    }

    /**
     * Validates the entire backup before changing storage. Store writes are snapshotted and rolled
     * back if any SharedPreferences/DataStore write or custom-profile rebuild fails.
     */
    fun restoreBackup(json: String): Int {
        val prepared = parseBackup(json)
        val oldStores = prepared.stores.keys.associateWith { name ->
            context.getSharedPreferences(name, Context.MODE_PRIVATE).all.toMap()
        }
        val oldSettings = if (prepared.settings != null) {
            runBlocking(Dispatchers.IO) { PetSettingsRepository(context).settingsFlow.first() }
        } else {
            null
        }

        val attemptedStores = mutableListOf<String>()
        var settingsRestoreAttempted = false
        try {
            prepared.stores.forEach { (name, values) ->
                attemptedStores += name
                replaceStore(name, values)
            }
            prepared.settings?.let { value ->
                settingsRestoreAttempted = true
                runBlocking(Dispatchers.IO) { PetSettingsRepository(context).restoreSettings(value) }
            }
            PetRegistry.initializeCustomProfile(context)
        } catch (error: Exception) {
            var rollbackError: Exception? = null
            attemptedStores.asReversed().forEach { name ->
                try {
                    replaceStore(name, oldStores[name].orEmpty())
                } catch (failure: Exception) {
                    if (rollbackError == null) rollbackError = failure else rollbackError?.addSuppressed(failure)
                }
            }
            if (settingsRestoreAttempted && oldSettings != null) {
                try {
                    runBlocking(Dispatchers.IO) { PetSettingsRepository(context).restoreSettings(oldSettings) }
                } catch (failure: Exception) {
                    if (rollbackError == null) rollbackError = failure else rollbackError?.addSuppressed(failure)
                }
            }
            try {
                PetRegistry.initializeCustomProfile(context)
            } catch (failure: Exception) {
                if (rollbackError == null) rollbackError = failure else rollbackError?.addSuppressed(failure)
            }
            if (rollbackError != null) {
                Log.e(TAG, "Backup restore failed and rollback was incomplete", rollbackError)
                throw IllegalStateException("Backup restore failed; rollback was incomplete.", error).apply {
                    addSuppressed(rollbackError)
                }
            }
            throw IllegalStateException("Backup restore failed; previous local data was restored.", error)
        }

        return prepared.stores.size + if (prepared.settings != null) 1 else 0
    }

    private fun parseBackup(json: String): PreparedBackup {
        val root = JSONObject(json)
        require(root.optString("format") == "pocket-familiar-backup") {
            "This is not a Pocket Familiar backup."
        }
        val version = root.opt("version")
        require(version is Number && version.toInt() in 1..2 && version.toDouble() == version.toInt().toDouble()) {
            "This backup version is not supported."
        }
        val stores = root.optJSONObject("stores")
            ?: throw IllegalArgumentException("Backup is missing its stores object.")

        val parsedStores = linkedMapOf<String, Map<String, Any>>()
        preferenceFiles.forEach { name ->
            if (stores.has(name)) {
                val values = stores.optJSONObject(name)
                    ?: throw IllegalArgumentException("Backup store '$name' is not a JSON object.")
                parsedStores[name] = values.toPreferenceMap(name)
            }
        }

        val settings = if (root.has("settings")) {
            val value = root.optJSONObject("settings")
                ?: throw IllegalArgumentException("Backup settings must be a JSON object.")
            value.toPetSettings()
        } else {
            null
        }
        require(parsedStores.isNotEmpty() || settings != null) {
            "Backup contains no recognized data to restore."
        }
        return PreparedBackup(parsedStores, settings)
    }

    private fun JSONObject.toPreferenceMap(storeName: String): Map<String, Any> {
        val result = linkedMapOf<String, Any>()
        val keys = keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val raw = get(key)
            result[key] = when (raw) {
                is String -> raw
                is Int -> raw
                is Long -> raw
                is Boolean -> raw
                is Number -> raw.toFloat().also {
                    require(it.isFinite()) { "Backup store '$storeName' contains a non-finite number at '$key'." }
                }
                is JSONArray -> raw.toStringSetStrict("$storeName.$key")
                else -> throw IllegalArgumentException("Unsupported value in backup store '$storeName' at '$key'.")
            }
        }
        return result
    }

    private fun JSONObject.toPetSettings(): PetSettings {
        fun number(key: String, default: Float, minimum: Float, maximum: Float): Float {
            if (!has(key)) return default
            val raw = get(key)
            require(raw is Number) { "Backup setting '$key' must be numeric." }
            val value = raw.toFloat()
            require(value.isFinite()) { "Backup setting '$key' must be finite." }
            return value.coerceIn(minimum, maximum)
        }

        fun boolean(key: String, default: Boolean): Boolean {
            if (!has(key)) return default
            return get(key) as? Boolean
                ?: throw IllegalArgumentException("Backup setting '$key' must be boolean.")
        }

        fun string(key: String, default: String): String {
            if (!has(key)) return default
            return get(key) as? String
                ?: throw IllegalArgumentException("Backup setting '$key' must be text.")
        }

        val defaults = PetSettings()
        val debugThemes = optJSONArray("debugThemeIds")?.toStringSetStrict("settings.debugThemeIds") ?: emptySet()
        return PetSettings(
            petSize = number("petSize", defaults.petSize, 0.5f, 2f),
            movementSpeed = number("movementSpeed", defaults.movementSpeed, 30f, 200f),
            animationSpeed = number("animationSpeed", defaults.animationSpeed, 0.1f, 2f),
            sleepEnabled = boolean("sleepEnabled", defaults.sleepEnabled),
            autoStartOnBoot = boolean("autoStartOnBoot", defaults.autoStartOnBoot),
            hapticFeedbackEnabled = boolean("hapticFeedbackEnabled", defaults.hapticFeedbackEnabled),
            selectedPetId = string("selectedPetId", defaults.selectedPetId),
            cleanMode = boolean("cleanMode", defaults.cleanMode),
            selectedThemeId = string("selectedThemeId", defaults.selectedThemeId),
            debugThemeIds = debugThemes,
            gyroscopeEnabled = boolean("gyroscopeEnabled", defaults.gyroscopeEnabled),
            keyboardClimbingLoopEnabled = boolean("keyboardClimbingLoopEnabled", defaults.keyboardClimbingLoopEnabled),
            surpriseVisitorsEnabled = boolean("surpriseVisitorsEnabled", defaults.surpriseVisitorsEnabled),
            topRestingEnabled = boolean("topRestingEnabled", defaults.topRestingEnabled),
            visitorSizeMultiplier = number("visitorSizeMultiplier", defaults.visitorSizeMultiplier, 0.5f, 2f),
            visitorIntervalSeconds = number("visitorIntervalSeconds", defaults.visitorIntervalSeconds, 15f, 300f),
        )
    }

    private fun JSONArray.toStringSetStrict(label: String): Set<String> = buildSet {
        for (index in 0 until length()) {
            val value = get(index)
            require(value is String) { "Backup value '$label' must contain only text values." }
            add(value)
        }
    }

    private fun replaceStore(name: String, values: Map<String, *>): Unit {
        val editor = context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear()
        values.forEach { (key, value) ->
            when (value) {
                is String -> editor.putString(key, value)
                is Int -> editor.putInt(key, value)
                is Long -> editor.putLong(key, value)
                is Float -> editor.putFloat(key, value)
                is Boolean -> editor.putBoolean(key, value)
                is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
                else -> throw IllegalArgumentException("Unsupported stored value type for '$name.$key'.")
            }
        }
        check(editor.commit()) { "Could not persist backup store '$name'." }
    }

    private companion object {
        const val TAG = "PocketBackupRepository"
    }
}
