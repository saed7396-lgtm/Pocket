package com.mikazuki.pocketfamiliar.model

/**
 * Resolves the active EMK form from a persisted override and the device's local hour.
 * Automatic mode uses the daytime window 06:00–17:59 and night mode otherwise.
 */
object FamiliarFormMode {
    fun isNight(formMode: String, hourOfDay: Int): Boolean = when (formMode) {
        "day" -> false
        "night" -> true
        else -> hourOfDay !in 6..17
    }
}
