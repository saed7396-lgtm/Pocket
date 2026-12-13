package com.mikazuki.pocketfamiliar

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.preferencesDataStoreFile
import com.mikazuki.pocketfamiliar.model.PetRegistry

class PocketFamiliarApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        migrateRemovedCharacterData()
        PetRegistry.initializeCustomProfile(this)
        installCrashReporter()
    }

    /**
     * Remove stored state for retired characters while preserving retained companions.
     */
    private fun migrateRemovedCharacterData() {
        val removedIds = setOf(
            "familiar", "emi", "kaelani", "mira", "seraphi_astrea",
            "seraphi_ascended", "seraphi_restored_human", "reincarnated_wolf",
            "kenney_owl", "kenney_rabbit", "kenney_frog", "moonwing",
            "shinobu_kocho", "shinobu_oshino",
        )
        listOf("familiar_progress", "familiar_gameplay", "familiar_memories").forEach { storeName ->
            val store = getSharedPreferences(storeName, Context.MODE_PRIVATE)
            val editor = store.edit()
            store.all.keys.filter { key -> removedIds.any { key.startsWith("${it}_") } }
                .forEach(editor::remove)
            editor.apply()
        }
        val memoryStore = getSharedPreferences("familiar_memories", Context.MODE_PRIVATE)
        val obsoleteMemoryIds = setOf(
            "memory_signal_fragment_00", "memory_seraphi_restored",
            "day_form_seen", "night_form_seen",
        )
        val memoryEditor = memoryStore.edit()
        memoryStore.all.forEach { (key, value) ->
            if (key.endsWith("_memories") && value is Set<*>) {
                val current = value.filterIsInstance<String>().toSet()
                val cleaned = current - obsoleteMemoryIds
                if (cleaned != current) memoryEditor.putStringSet(key, cleaned)
            }
            if (obsoleteMemoryIds.any { key.endsWith("_memory_at_$it") }) memoryEditor.remove(key)
        }
        memoryEditor.apply()
        getSharedPreferences("seraphi_progress", Context.MODE_PRIVATE).edit().clear().apply()
        preferencesDataStoreFile("story_progress").delete()
    }

    /**
     * Catches unhandled exceptions, writes a summary to SharedPreferences, then
     * re-throws to let the system handle the crash normally.
     * MainActivity reads this on the next launch and shows an AlertDialog so the
     * user can report the error without needing Logcat.
     */
    private fun installCrashReporter() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val report = buildString {
                    appendLine(throwable.javaClass.name + ": " + throwable.message)
                    throwable.stackTrace.take(10).forEach { frame ->
                        appendLine("  at ${frame.className}.${frame.methodName}" +
                                "(${frame.fileName}:${frame.lineNumber})")
                    }
                    throwable.cause?.let { cause ->
                        appendLine("Caused by: ${cause.javaClass.name}: ${cause.message}")
                        cause.stackTrace.take(5).forEach { frame ->
                            appendLine("  at ${frame.className}.${frame.methodName}" +
                                    "(${frame.fileName}:${frame.lineNumber})")
                        }
                    }
                }
                getSharedPreferences(CRASH_PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_LAST_CRASH, report)
                    .commit()   // commit() is synchronous — must finish before process dies
            } catch (_: Exception) {
                // Never let the reporter itself crash
            }
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }

    companion object {
        const val CRASH_PREFS = "pf_crash"
        const val KEY_LAST_CRASH = "last_crash"
    }
}
