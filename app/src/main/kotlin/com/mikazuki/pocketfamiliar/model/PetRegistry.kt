package com.mikazuki.pocketfamiliar.model

import android.content.Context
import com.mikazuki.pocketfamiliar.R
import com.mikazuki.pocketfamiliar.pet.animation.PetAnimation
import com.mikazuki.pocketfamiliar.pet.animation.stripFrames
import com.mikazuki.pocketfamiliar.pet.physics.FamiliarPhysicsProfile

object PetRegistry {
    private const val DEFAULT_PET_ID = "pet"
    private val customBaseIds = setOf("pet", "pimon", "hsin")
    private var customBaseId = DEFAULT_PET_ID
    private var customName = "My Familiar"
    private var customPersonality = "balanced"
    private var customTint = 0x00000000
    private var customAccessory = "none"
    private var customProfile: PetProfile? = null

    val all: List<PetProfile>
        get() = builtInProfiles() + listOfNotNull(customProfile)

    private fun builtInProfiles(): List<PetProfile> =
        listOf(petCompanion(), blueHairedGirl(), monoPixelTest(), maleHero(), pimon(), hsin(), abby(), redBouncer(), sonic(), forestFairy())

    fun initializeCustomProfile(context: Context) {
        val prefs = context.getSharedPreferences("custom_familiar", Context.MODE_PRIVATE)
        if (!prefs.contains("display_name")) {
            customProfile = null
            return
        }
        customBaseId = prefs.getString("base_id", DEFAULT_PET_ID)
            ?.takeIf { it in customBaseIds } ?: DEFAULT_PET_ID
        if (prefs.getString("base_id", DEFAULT_PET_ID) != customBaseId) {
            prefs.edit().putString("base_id", customBaseId).apply()
        }
        customName = prefs.getString("display_name", "My Familiar") ?: "My Familiar"
        customPersonality = prefs.getString("personality", "balanced") ?: "balanced"
        customTint = prefs.getInt("visual_tint", 0x00000000)
        customAccessory = prefs.getString("visual_accessory", "none")
            ?.takeIf { it in setOf("none", "halo", "crown", "star", "bow") } ?: "none"
        customProfile = buildCustomProfile()
    }

    fun saveCustomProfile(context: Context, name: String, baseId: String, personalityId: String = "balanced", visualTint: Int = 0x00000000, visualAccessory: String = "none") {
        val safeName = name.trim().take(24).ifBlank { "My Familiar" }
        val safeBase = baseId.takeIf { it in customBaseIds } ?: DEFAULT_PET_ID
        context.getSharedPreferences("custom_familiar", Context.MODE_PRIVATE).edit()
            .putString("display_name", safeName)
            .putString("base_id", safeBase)
            .putString("personality", personalityId.takeIf { it in setOf("playful", "calm", "social", "balanced") } ?: "balanced")
            .putInt("visual_tint", visualTint)
            .putString("visual_accessory", visualAccessory.takeIf { it in setOf("none", "halo", "crown", "star", "bow") } ?: "none")
            .apply()
        customName = safeName
        customBaseId = safeBase
        customPersonality = personalityId.takeIf { it in setOf("playful", "calm", "social", "balanced") } ?: "balanced"
        customTint = visualTint
        customAccessory = visualAccessory.takeIf { it in setOf("none", "halo", "crown", "star", "bow") } ?: "none"
        customProfile = buildCustomProfile()
    }

    private fun buildCustomProfile(): PetProfile {
        val base = builtInProfiles().firstOrNull { it.id == customBaseId } ?: petCompanion()
        val behavior = when (customPersonality) {
            "playful" -> FamiliarBehaviorProfile(0.03f, 0.05f, 0.04f, 0.18f, 0.28f, 0.42f, 700L..2_000L)
            "calm" -> FamiliarBehaviorProfile(0.24f, 0.08f, 0.16f, 0.05f, 0.38f, 0.09f, 2_500L..5_500L)
            "social" -> FamiliarBehaviorProfile(0.07f, 0.06f, 0.08f, 0.20f, 0.42f, 0.17f, 1_000L..2_800L)
            else -> base.behavior
        }
        return base.copy(
            id = "custom_familiar",
            displayName = customName,
            description = "Your original familiar, inspired by ${base.displayName}, with a ${customPersonality} personality.",
            behavior = behavior,
            visualTint = customTint.takeIf { it != 0 },
            visualAccessory = customAccessory,
            galleryCategory = FamiliarGalleryCategory.MY_CREATION,
            usesSpecialCharacterRuntime = false,
        )
    }

    fun getById(id: String): PetProfile =
        if (id == "custom_familiar") customProfile ?: petCompanion()
        else builtInProfiles().find { it.id == id } ?: petCompanion()

    fun getRuntimeProfile(id: String): PetProfile {
        if (id != "custom_familiar") return getById(id)
        val base = getRuntimeProfile(customBaseId)
        return base.copy(
            id = "custom_familiar",
            displayName = customName,
            description = "Your original familiar, inspired by ${base.displayName}, with a ${customPersonality} personality.",
            behavior = customProfile?.behavior ?: base.behavior,
            preferences = customProfile?.preferences ?: base.preferences,
            physics = customProfile?.physics ?: base.physics,
            visualTint = customProfile?.visualTint,
            visualAccessory = customProfile?.visualAccessory ?: "none",
            galleryCategory = FamiliarGalleryCategory.MY_CREATION,
            usesSpecialCharacterRuntime = false,
        )
    }

    /** Internal template based on the retained Pet animation pack. */
    private fun baseProfile(): PetProfile {
        val idle = PetAnimation(stripFrames(R.drawable.pet_anim_idle, 4), 320)
        val walk = PetAnimation(stripFrames(R.drawable.pet_anim_walk, 4), 150)
        val run = PetAnimation(stripFrames(R.drawable.pet_anim_run, 4), 105)
        val jumpLand = PetAnimation(stripFrames(R.drawable.pet_anim_jump_land, 4), 130, loop = false)
        val special = PetAnimation(stripFrames(R.drawable.pet_anim_special, 4), 160, loop = false)
        val happy = PetAnimation(stripFrames(R.drawable.pet_anim_happy, 3), 230, loop = false)
        val sleep = PetAnimation(stripFrames(R.drawable.pet_anim_sleep, 2), 900)
        return PetProfile(
            id = "profile_template",
            displayName = "Profile Template",
            description = "Internal profile template.",
            previewResId = R.drawable.pet_anim_idle,
            idleAnim = idle, walkAnim = walk, runAnim = run, sleepAnim = sleep,
            fallAnim = jumpLand, climbAnim = walk, jumpAnim = jumpLand,
            holdAnim = idle, throwAnim = special, hardLandAnim = jumpLand,
            recoverAnim = idle, eatAnim = idle, groomAnim = idle, happyAnim = happy,
            musicAnim = idle, musicAnimationOrder = emptyList(), stepAnim = walk, chargingAnim = idle,
            lowBatteryAnim = idle, deepSleepAnim = sleep,
            preferences = FamiliarPreferences(
                favoriteInterests = setOf(FamiliarInterest.PLAY, FamiliarInterest.WALKING),
                favoriteTouch = setOf(TouchInteraction.PET, TouchInteraction.JUGGLE, TouchInteraction.CATCH),
                lessPreferredInterests = setOf(FamiliarInterest.READING),
            ),
            physics = FamiliarPhysicsProfile(mass = 0.85f, restitution = 0.42f, airDrag = 0.58f),
            proceduralMotion = false,
        )
    }

/** Separate MonoPixelArt test character. Uses the pack's no-weapon sprite strips. */
    private fun monoPixelTest(): PetProfile {
        fun animation(resId: Int, frameCount: Int, frameMs: Long, loop: Boolean = true) =
            PetAnimation(stripFrames(resId, frameCount), frameMs, loop)

        val idle = animation(R.drawable.mono_test_idle, 11, 260)
        val walk = animation(R.drawable.mono_test_walk, 10, 135)
        val run = animation(R.drawable.mono_test_run, 8, 105)
        val jump = animation(R.drawable.mono_test_jump, 6, 115, loop = false)
        val fall = animation(R.drawable.mono_test_fall, 4, 145)
        val climb = animation(R.drawable.mono_test_climb, 6, 165)
        val sleep = animation(R.drawable.mono_test_sleep, 5, 650)
        val special = animation(R.drawable.mono_test_special, 11, 125, loop = false)
        val dash = animation(R.drawable.mono_test_dash, 5, 90, loop = false)
        val hurt = animation(R.drawable.mono_test_hurt, 3, 180, loop = false)

        return baseProfile().copy(
            id = "mono_pixel_test",
            galleryCategory = FamiliarGalleryCategory.EXPERIMENTAL,
            displayName = "MonoPixelArt · Test Warrior",
            description = "A test familiar using MonoPixelArt's free animated character pack.",
            previewResId = R.drawable.mono_test_preview,
            idleAnim = idle,
            walkAnim = walk,
            runAnim = run,
            sleepAnim = sleep,
            fallAnim = fall,
            climbAnim = climb,
            jumpAnim = jump,
            holdAnim = fall,
            throwAnim = special,
            hardLandAnim = hurt,
            eatAnim = idle,
            groomAnim = idle,
            happyAnim = idle,
            musicAnim = idle,
            musicAnimationOrder = emptyList(),
            stepAnim = walk,
            chargingAnim = idle,
            lowBatteryAnim = idle,
            deepSleepAnim = sleep,
            // Keep the warrior's sword flourish for explicit special-action triggers,
            // not as an unrelated music or idle animation.
            recoverAnim = idle,
            behavior = FamiliarBehaviorProfile(
                sleepWeight = 0.10f,
                eatWeight = 0.03f,
                groomWeight = 0.03f,
                happyWeight = 0f,
                walkWeight = 0.42f,
                runWeight = 0.22f,
                idleDelayMs = 2_500L..4_500L,
            ),
            physics = FamiliarPhysicsProfile(mass = 0.78f, gravityScale = 0.95f, airDrag = 0.70f, restitution = 0.35f),
        )
    }

    /** Ozzbit Games free male hero. Full movement and action strips load from its manifest. */
    private fun maleHero() = baseProfile().copy(
        id = "male_hero",
        galleryCategory = FamiliarGalleryCategory.EXPERIMENTAL,
        usesSpecialCharacterRuntime = true,
        displayName = "Male Hero",
        description = "A pixel-art adventurer with animated idle, movement, jump, fall, and action sequences. Art by Ozzbit Games.",
        previewResId = R.drawable.special_male_hero_avatar,
        physics = FamiliarPhysicsProfile(mass = 0.82f, gravityScale = 0.96f, airDrag = 0.68f, restitution = 0.34f),
        proceduralMotion = false,
    )

    /**
     * Original imported horizontal-strip characters. Each action uses its own
     * transparent 200x200-cell strip; genuine frame animation replaces procedural
     * bobbing so movement remains faithful to the supplied artwork.
     */
    private fun sourcePackCharacter(
        id: String,
        name: String,
        description: String,
        idleResId: Int,
        walkResId: Int,
        runResId: Int,
        jumpLandResId: Int,
        specialResId: Int,
        happyResId: Int,
        sleepResId: Int,
    ): PetProfile {
        val idle = PetAnimation(stripFrames(idleResId, 4), 320)
        val walk = PetAnimation(stripFrames(walkResId, 4), 150)
        val run = PetAnimation(stripFrames(runResId, 4), 105)
        val jumpLand = PetAnimation(stripFrames(jumpLandResId, 4), 130, loop = false)
        val special = PetAnimation(stripFrames(specialResId, 4), 160, loop = false)
        val happy = PetAnimation(stripFrames(happyResId, 3), 230, loop = false)
        val sleep = PetAnimation(stripFrames(sleepResId, 2), 900)

        return baseProfile().copy(
            id = id,
            displayName = name,
            description = description,
            previewResId = idleResId,
            idleAnim = idle,
            walkAnim = walk,
            runAnim = run,
            sleepAnim = sleep,
            fallAnim = jumpLand,
            climbAnim = walk,
            jumpAnim = jumpLand,
            // This seven-action pack has no dedicated hold/eat/groom/dance
            // artwork. Reuse neutral idle rather than mislabeling unrelated art.
            holdAnim = idle,
            throwAnim = special,
            hardLandAnim = jumpLand,
            recoverAnim = idle,
            eatAnim = idle,
            groomAnim = idle,
            happyAnim = happy,
            musicAnim = idle,
            musicAnimationOrder = emptyList(),
            stepAnim = walk,
            chargingAnim = idle,
            lowBatteryAnim = idle,
            deepSleepAnim = sleep,
            proceduralMotion = false,
        )
    }

    /** Regular built-in companion imported through the standard sprite-strip pipeline. */
    private fun blueHairedGirl(): PetProfile {
        fun animation(resId: Int, frames: Int, fps: Int, loop: Boolean = true) =
            PetAnimation(stripFrames(resId, frames), 1_000L / fps, loop)

        val idle = animation(R.drawable.blue_haired_girl_anim_idle, 8, 6)
        val walk = animation(R.drawable.blue_haired_girl_anim_walk, 10, 9)
        val run = animation(R.drawable.blue_haired_girl_anim_run, 8, 12)
        val jump = animation(R.drawable.blue_haired_girl_anim_jump, 6, 8, loop = false)
        val fall = animation(R.drawable.blue_haired_girl_anim_fall, 4, 8)
        val land = animation(R.drawable.blue_haired_girl_anim_land, 4, 8, loop = false)
        val dance = animation(R.drawable.blue_haired_girl_anim_dance, 8, 9)

        return baseProfile().copy(
            id = "blue_haired_girl",
            displayName = "Blue-haired Girl",
            description = "A blue-haired companion with expressive movement and a dance animation.",
            previewResId = R.drawable.blue_haired_girl_preview,
            idleAnim = idle,
            walkAnim = walk,
            runAnim = run,
            sleepAnim = idle,
            fallAnim = fall,
            climbAnim = walk,
            jumpAnim = jump,
            holdAnim = idle,
            throwAnim = jump,
            hardLandAnim = land,
            recoverAnim = idle,
            eatAnim = idle,
            groomAnim = idle,
            // The pack has dance art but no dedicated happy reaction.
            // Keep ordinary touch reactions neutral; dance belongs to music.
            happyAnim = idle,
            musicAnim = dance,
            musicAnimationOrder = listOf("dance"),
            stepAnim = walk,
            chargingAnim = idle,
            lowBatteryAnim = idle,
            deepSleepAnim = idle,
            behavior = FamiliarBehaviorProfile(
                sleepWeight = 0.10f,
                eatWeight = 0.03f,
                groomWeight = 0.04f,
                happyWeight = 0.10f,
                walkWeight = 0.48f,
                runWeight = 0.25f,
                idleDelayMs = 2_000L..4_000L,
            ),
            physics = FamiliarPhysicsProfile(
                mass = 0.78f,
                gravityScale = 0.94f,
                airDrag = 0.72f,
                restitution = 0.34f,
            ),
            proceduralMotion = false,
        )
    }

    /** Manifest-driven Abby character. Its portrait is generated by the import workflow into drawable-nodpi. */
    private fun abby() = baseProfile().copy(
        id = "abby",
        galleryCategory = FamiliarGalleryCategory.SPECIAL_COMPANION,
        usesSpecialCharacterRuntime = true,
        displayName = "Abby",
        description = "A curious little companion with a complete set of expressive animations.",
        previewResId = R.drawable.special_abby_avatar,
        physics = FamiliarPhysicsProfile(
            mass = 0.78f,
            gravityScale = 0.94f,
            airDrag = 0.72f,
            restitution = 0.32f,
        ),
        proceduralMotion = false,
    )

    /** Manifest-driven Forest Fairy. Portrait is generated from its own animation pack during import. */
    private fun forestFairy() = baseProfile().copy(
        id = "forest_fairy",
        galleryCategory = FamiliarGalleryCategory.SPECIAL_COMPANION,
        usesSpecialCharacterRuntime = true,
        displayName = "Forest Fairy",
        description = "A gentle woodland fairy with a full collection of expressive animations.",
        previewResId = R.drawable.special_forest_fairy_avatar,
        physics = FamiliarPhysicsProfile(
            mass = 0.68f,
            gravityScale = 0.88f,
            airDrag = 0.78f,
            restitution = 0.40f,
        ),
        proceduralMotion = false,
    )

    /** Manifest-driven Red Bouncer. Portrait is generated from its idle sprite by the import workflow. */
    private fun redBouncer() = baseProfile().copy(
        id = "red_bouncer",
        galleryCategory = FamiliarGalleryCategory.SPECIAL_COMPANION,
        usesSpecialCharacterRuntime = true,
        displayName = "Red Bouncer",
        description = "A vivid red, expressive companion with a complete set of animated actions.",
        previewResId = R.drawable.special_red_bouncer_avatar,
        physics = FamiliarPhysicsProfile(
            mass = 0.62f,
            gravityScale = 0.86f,
            airDrag = 0.76f,
            restitution = 0.58f,
        ),
        proceduralMotion = false,
    )

    /** Manifest-driven Sonic character. Animation strips and portrait are generated by the special-pack importer. */
    private fun sonic() = baseProfile().copy(
        id = "sonic",
        galleryCategory = FamiliarGalleryCategory.SPECIAL_COMPANION,
        usesSpecialCharacterRuntime = true,
        displayName = "Sonic",
        description = "A speedy red hedgehog with expressive movement, reactions, and special-action animations.",
        previewResId = R.drawable.special_sonic_avatar,
        // Keep Sonic lively, but avoid a constant sprint loop or overly explosive throws.
        behavior = FamiliarBehaviorProfile(
            sleepWeight = 0.08f,
            eatWeight = 0.05f,
            groomWeight = 0.10f,
            happyWeight = 0.17f,
            walkWeight = 0.46f,
            runWeight = 0.14f,
            idleDelayMs = 4_000L..7_000L,
        ),
        physics = FamiliarPhysicsProfile(
            mass = 0.82f,
            gravityScale = 0.96f,
            airDrag = 0.78f,
            restitution = 0.34f,
            floorFriction = 0.70f,
            maxThrowSpeed = 1_900f,
        ),
        proceduralMotion = false,
    )

    private fun pimon() = sourcePackCharacter(
        id = "pimon",
        name = "Pimon",
        description = "A bright little adventurer with a full set of animated actions.",
        idleResId = R.drawable.pimon_anim_idle,
        walkResId = R.drawable.pimon_anim_walk,
        runResId = R.drawable.pimon_anim_run,
        jumpLandResId = R.drawable.pimon_anim_jump_land,
        specialResId = R.drawable.pimon_anim_special,
        happyResId = R.drawable.pimon_anim_happy,
        sleepResId = R.drawable.pimon_anim_sleep,
    )

    private fun hsin() = sourcePackCharacter(
        id = "hsin",
        name = "Hsin",
        description = "A thoughtful companion with expressive movement and reactions.",
        idleResId = R.drawable.hsin_anim_idle,
        walkResId = R.drawable.hsin_anim_walk,
        runResId = R.drawable.hsin_anim_run,
        jumpLandResId = R.drawable.hsin_anim_jump_land,
        specialResId = R.drawable.hsin_anim_special,
        happyResId = R.drawable.hsin_anim_happy,
        sleepResId = R.drawable.hsin_anim_sleep,
    )

    private fun petCompanion() = sourcePackCharacter(
        id = "pet",
        name = "Pet",
        description = "Your animated little companion, ready to wander, play, and nap.",
        idleResId = R.drawable.pet_anim_idle,
        walkResId = R.drawable.pet_anim_walk,
        runResId = R.drawable.pet_anim_run,
        jumpLandResId = R.drawable.pet_anim_jump_land,
        specialResId = R.drawable.pet_anim_special,
        happyResId = R.drawable.pet_anim_happy,
        sleepResId = R.drawable.pet_anim_sleep,
    )
}
