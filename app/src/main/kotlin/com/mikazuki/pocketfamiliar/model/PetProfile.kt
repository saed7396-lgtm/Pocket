package com.mikazuki.pocketfamiliar.model

import com.mikazuki.pocketfamiliar.pet.animation.PetAnimation
import com.mikazuki.pocketfamiliar.pet.behavior.PetState
import com.mikazuki.pocketfamiliar.pet.physics.FamiliarPhysicsProfile

/** Weighted autonomous personality used while choosing the next idle behavior. */
data class FamiliarBehaviorProfile(
    val sleepWeight: Float = 0.10f,
    val eatWeight: Float = 0.07f,
    val groomWeight: Float = 0.07f,
    val happyWeight: Float = 0.06f,
    val walkWeight: Float = 0.44f,
    val runWeight: Float = 0.26f,
    val idleDelayMs: LongRange = 1_500L..4_000L,
)

enum class FamiliarGalleryCategory {
    COMPANION,
    SPECIAL_COMPANION,
    EXPERIMENTAL,
    MY_CREATION,
}

/** Defines one selectable familiar, its animations, preferences, and physical feel. */
data class PetProfile(
    val id: String,
    val displayName: String,
    val description: String,
    val previewResId: Int,
    val idleAnim: PetAnimation,
    val walkAnim: PetAnimation,
    val runAnim: PetAnimation,
    val sleepAnim: PetAnimation,
    val fallAnim: PetAnimation,
    val climbAnim: PetAnimation,
    val jumpAnim: PetAnimation,
    val holdAnim: PetAnimation = fallAnim,
    val throwAnim: PetAnimation = jumpAnim,
    val hardLandAnim: PetAnimation = fallAnim,
    val recoverAnim: PetAnimation = idleAnim,
    val eatAnim: PetAnimation = idleAnim,
    val groomAnim: PetAnimation = idleAnim,
    val happyAnim: PetAnimation = idleAnim,
    val musicAnim: PetAnimation = idleAnim,
    /** Ordered music-reaction categories; unavailable categories are skipped. */
    val musicAnimationOrder: List<String> = listOf("dance", "happy", "curious", "interact", "special_ability"),
    val musicPerformanceStyle: MusicPerformanceStyle = MusicPerformanceStyle.PLAYFUL,
    val musicAnimationRoles: Map<String, MusicAnimationRole> = emptyMap(),
    val stepAnim: PetAnimation = walkAnim,
    val chargingAnim: PetAnimation = sleepAnim,
    val lowBatteryAnim: PetAnimation = sleepAnim,
    val deepSleepAnim: PetAnimation = sleepAnim,
    val preferences: FamiliarPreferences = FamiliarPreferences(),
    val physics: FamiliarPhysicsProfile = FamiliarPhysicsProfile(),
    val behavior: FamiliarBehaviorProfile = FamiliarBehaviorProfile(),
    /** Enables state-aware bob/squash/lean motion for a single-frame familiar-form sprite. */
    val proceduralMotion: Boolean = false,
    /** Optional overlay tint for earned character forms. */
    val visualTint: Int? = null,
    /** Procedural cosmetic overlay for user-created familiars. */
    val visualAccessory: String = "none",
    /** Stable gallery classification, independent of character IDs in the UI. */
    val galleryCategory: FamiliarGalleryCategory = FamiliarGalleryCategory.COMPANION,
    /** True when animations must come from the manifest-driven special-character pack. */
    val usesSpecialCharacterRuntime: Boolean = false,
) {
    fun animationForState(state: PetState): PetAnimation = when (state) {
        is PetState.Idle -> idleAnim
        is PetState.WalkLeft,
        is PetState.WalkRight -> walkAnim
        is PetState.RunLeft,
        is PetState.RunRight -> runAnim
        is PetState.Sleep -> sleepAnim
        is PetState.DeepSleep -> deepSleepAnim
        is PetState.Falling -> fallAnim
        is PetState.Held -> holdAnim
        is PetState.Thrown -> throwAnim
        is PetState.HardLanding -> hardLandAnim
        // Recovery is a neutral physical transition, not an automatic happy reaction.
        is PetState.Recovering -> recoverAnim
        is PetState.Eating -> eatAnim
        is PetState.Grooming -> groomAnim
        is PetState.Happy -> happyAnim
        is PetState.Music -> musicAnim
        is PetState.StepActivity -> stepAnim
        is PetState.Charging -> chargingAnim
        is PetState.LowBattery -> lowBatteryAnim
        is PetState.ClimbLeft,
        is PetState.ClimbRight,
        is PetState.CeilingCrawlLeft,
        is PetState.CeilingCrawlRight -> climbAnim
        is PetState.Jumping -> jumpAnim
    }

    fun isFlippedForState(state: PetState): Boolean = when (state) {
        is PetState.WalkLeft,
        is PetState.RunLeft,
        is PetState.ClimbLeft,
        is PetState.CeilingCrawlLeft -> true
        else -> false
    }
}
