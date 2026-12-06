package com.mikazuki.pocketfamiliar.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Portable backup file for locally stored gameplay data. The user can place
 * the JSON file in Google Drive or another cloud-storage provider via Android's
 * document picker. This is user-controlled file backup, not live cloud sync.
 */
class PocketBackupRepository(private val context: Context) {
    private val preferenceFiles = listOf(
        "familiar_progress",
        "familiar_gameplay",
        "familiar_memories",
        "custom_familiar",
    )

    fun createBackup(): String {
        val root = JSONObject()
            .put("format", "pocket-familiar-backup")
            .put("version", 1)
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
        return root.put("stores", stores).toString(2)
    }

    fun restoreBackup(json: String): Int {
        val root = JSONObject(json)
        require(root.optString("format") == "pocket-familiar-backup") { "This is not a Pocket Familiar backup." }
        require(root.optInt("version") == 1) { "This backup version is not supported." }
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
                    is JSONArray -> {
                        val set = buildSet {
                            for (i in 0 until value.length()) add(value.optString(i))
                        }
                        editor.putStringSet(key, set)
                    }
                }
            }
            editor.apply()
            restored++
        }
        return restored
    }
}
