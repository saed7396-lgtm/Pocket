package com.mikazuki.pocketfamiliar.model

/**
 * Snapshot of user-controlled pet settings.
 * Exposed as a data class so callers can compare instances cheaply.
 */
data class PetSettings(
    /** Scale factor for the pet sprite, range 0.5–2.0. */
    val petSize: Float = 1.0f,
    /** Pixels per second the pet walks. */
    val movementSpeed: Float = 80f,
    /** Animation playback multiplier; 1.0 is the sprite pack's authored frame rate. */
    val animationSpeed: Float = 1.0f,
    /** Whether the pet is allowed to enter the SLEEP state. */
    val sleepEnabled: Boolean = true,
    /** Whether collision and throw events may trigger device vibration. */
    val hapticFeedbackEnabled: Boolean = true,
    /** Whether the service should restart automatically after device boot. */
    val autoStartOnBoot: Boolean = false,
    /** Identifier for the selected pet sprite pack. */
    val selectedPetId: String = "pet",
    /** Hide the decorative theme overlay while keeping the character visible. */
    val cleanMode: Boolean = true,
    /** Identifier for the active earned cosmetic screen theme. */
    val selectedThemeId: String = FamiliarThemeCatalog.DEFAULT_THEME_ID,
    /** Debug-only theme ids that can be stacked regardless of unlock state. */
    val debugThemeIds: Set<String> = emptySet(),
    /** Enable tilt steering from the device rotation vector sensor. */
    val gyroscopeEnabled: Boolean = false,
    /** Loop the companion around the keyboard while it is visible. Enabled by default. */
    val keyboardClimbingLoopEnabled: Boolean = true,
    /** Occasionally bring another unlocked familiar in from a top corner. */
    val surpriseVisitorsEnabled: Boolean = true,
    /** Let the active familiar choose top-edge perches and its personal favorite spot. */
    val topRestingEnabled: Boolean = true,
    /** Visitor size relative to the active familiar; 1.0 means exactly the same size. */
    val visitorSizeMultiplier: Float = 1.0f,
    /** Average interval between surprise visitors, in seconds. */
    val visitorIntervalSeconds: Float = 60f,
    /** Playback rate for animated character previews in the gallery. */
    val galleryPlaybackSpeed: Float = 1.0f,
    /** Scale for prominent app action buttons. */
    val buttonScale: Float = 1.0f,
)