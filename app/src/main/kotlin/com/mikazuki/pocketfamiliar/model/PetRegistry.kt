package com.mikazuki.pocketfamiliar.model

import android.content.Context
import com.mikazuki.pocketfamiliar.R
import com.mikazuki.pocketfamiliar.pet.animation.PetAnimation
import com.mikazuki.pocketfamiliar.pet.animation.atlasFrames
import com.mikazuki.pocketfamiliar.pet.animation.resourceFrames
import com.mikazuki.pocketfamiliar.pet.animation.stripFrames
import com.mikazuki.pocketfamiliar.pet.physics.FamiliarPhysicsProfile

object PetRegistry {

    private var customBaseId: String = "emi"
    private var customName: String = "My Familiar"
    private var customPersonality: String = "balanced"
    private var customTint: Int = 0x00000000
    private var customAccessory: String = "none"
    private var customProfile: PetProfile? = null
    private var seraphiAscendedUnlocked: Boolean = false
    private var seraphiHumanUnlocked: Boolean = false

    val all: List<PetProfile>
        get() = builtInProfiles() + listOfNotNull(customProfile)

    private fun builtInProfiles(): List<PetProfile> = listOfNotNull(
            familiar(),
            monoPixelTest(),
            kenneyOwl(),
            kenneyRabbit(),
            kenneyFrog(),
            seraphiBase(),
            seraphiAscended().takeIf { seraphiAscendedUnlocked },
            seraphiRestoredHuman().takeIf { seraphiHumanUnlocked },
            moonwing(),
            emi(),
            kaelani(),
            mira(),
            pimon(),
            hsin(),
            petCompanion(),
            reincarnatedWolf(),
            abby(),
            redBouncer(),
            shinobuKocho(),
            shinobuOshino(),
        )

    fun initializeCustomProfile(context: Context) {
        seraphiAscendedUnlocked = context.getSharedPreferences("seraphi_progress", Context.MODE_PRIVATE).getBoolean("ascended_unlocked", false)
        seraphiHumanUnlocked = context.getSharedPreferences("seraphi_progress", Context.MODE_PRIVATE).getBoolean("human_unlocked", false)
        val prefs = context.getSharedPreferences("custom_familiar", Context.MODE_PRIVATE)
        if (!prefs.contains("display_name")) {
            customProfile = null
            return
        }
        customBaseId = prefs.getString("base_id", "emi") ?: "emi"
        customName = prefs.getString("display_name", "My Familiar") ?: "My Familiar"
        customPersonality = prefs.getString("personality", "balanced") ?: "balanced"
        customTint = prefs.getInt("visual_tint", 0x00000000)
        customAccessory = prefs.getString("visual_accessory", "none")?.takeIf { it in setOf("none", "halo", "crown", "star", "bow") } ?: "none"
        customProfile = buildCustomProfile()
    }

    fun saveCustomProfile(context: Context, name: String, baseId: String, personalityId: String = "balanced", visualTint: Int = 0x00000000, visualAccessory: String = "none") {
        val safeName = name.trim().take(24).ifBlank { "My Familiar" }
        val safeBase = baseId.takeIf { candidate -> builtInProfiles().any { it.id == candidate && candidate in setOf("emi", "kaelani", "mira") } } ?: "emi"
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
        val base = builtInProfiles().firstOrNull { it.id == customBaseId } ?: emi()
        return base.copy(
            id = "custom_familiar",
            displayName = customName,
            description = "Your original familiar, inspired by ${base.displayName}, with a ${customPersonality} personality.",
            behavior = when (customPersonality) {
                "playful" -> FamiliarBehaviorProfile(
                    sleepWeight = 0.03f, eatWeight = 0.05f, groomWeight = 0.04f,
                    happyWeight = 0.18f, walkWeight = 0.28f, runWeight = 0.42f,
                    idleDelayMs = 700L..2_000L,
                )
                "calm" -> FamiliarBehaviorProfile(
                    sleepWeight = 0.24f, eatWeight = 0.08f, groomWeight = 0.16f,
                    happyWeight = 0.05f, walkWeight = 0.38f, runWeight = 0.09f,
                    idleDelayMs = 2_500L..5_500L,
                )
                "social" -> FamiliarBehaviorProfile(
                    sleepWeight = 0.07f, eatWeight = 0.06f, groomWeight = 0.08f,
                    happyWeight = 0.20f, walkWeight = 0.42f, runWeight = 0.17f,
                    idleDelayMs = 1_000L..2_800L,
                )
                else -> base.behavior
            },
            visualTint = customTint.takeIf { it != 0 },
            visualAccessory = customAccessory,
        )
    }

    fun getById(id: String): PetProfile =
        if (id == "custom_familiar") customProfile ?: builtInProfiles().first()
        else builtInProfiles().find { it.id == id } ?: builtInProfiles().first()

    /**
     * EMK form selection is driven by the overlay service's persisted local-time
     * mode. Day attendants use Runtime V2 action strips; night forms currently use
     * bundled spirit illustrations with state-aware procedural motion. Missing
     * day actions fall back to that character's idle strip.
     */
    fun getRuntimeProfile(id: String, useFamiliarForm: Boolean): PetProfile {
        if (id == "custom_familiar") {
            val base = getRuntimeProfile(customBaseId, useFamiliarForm)
            return base.copy(
                id = "custom_familiar",
                displayName = customName,
                description = "Your original familiar, inspired by ${base.displayName}, with a ${customPersonality} personality.",
                behavior = customProfile?.behavior ?: base.behavior,
                preferences = customProfile?.preferences ?: base.preferences,
                physics = customProfile?.physics ?: base.physics,
                visualTint = customProfile?.visualTint,
                visualAccessory = customProfile?.visualAccessory ?: "none",
            )
        }
        if (!useFamiliarForm) {
            val base = getById(id)
            return EmkRuntimeV2.profileOrNull(base) ?: base
        }
        return when (id) {
            "emi" -> staticFamiliarProfile(emi(), R.drawable.emi_night, "Sparkborn Trickster")
            "kaelani" -> staticFamiliarProfile(kaelani(), R.drawable.kaelani_night, "Bloom Spirit")
            "mira" -> staticFamiliarProfile(mira(), R.drawable.mira_night, "Dreamwatch Scholar")
            else -> getById(id)
        }
    }

    fun setSeraphiAscendedUnlocked(context: Context, unlocked: Boolean) {
        seraphiAscendedUnlocked = unlocked
        context.getSharedPreferences("seraphi_progress", Context.MODE_PRIVATE).edit()
            .putBoolean("ascended_unlocked", unlocked).apply()
    }

    fun setSeraphiHumanUnlocked(context: Context, unlocked: Boolean) {
        seraphiHumanUnlocked = unlocked
        context.getSharedPreferences("seraphi_progress", Context.MODE_PRIVATE).edit()
            .putBoolean("human_unlocked", unlocked).apply()
    }

    private fun seraphiRestoredHuman(): PetProfile = seraphiBase().copy(
        id = "seraphi_restored_human",
        displayName = "Seraphi · Restored Human",
        description = "Seraphi’s human form, restored through the completed final chapter.",
        visualTint = 0xFFE7D6FF.toInt(),
    )

    private fun seraphiAscended(): PetProfile = seraphiBase().copy(
        id = "seraphi_ascended",
        displayName = "Seraphi · Ascended Spirit",
        description = "Seraphi\u2019s celestial power restored through the bonds of all three attendants.",
        visualTint = 0xFFFFD98A.toInt(),
    )

    private fun seraphiBase(): PetProfile {
        val celestial = PetAnimation(resourceFrames(R.drawable.seraphi_launcher_foreground), 520)
        return familiar().copy(
            id = "seraphi_astrea",
            displayName = "Seraphi · Base Spirit",
            description = "The sealed Celestial Keeper, waiting for her attendants.",
            previewResId = R.drawable.seraphi_launcher_foreground,
            idleAnim = celestial,
            walkAnim = celestial,
            runAnim = celestial,
            sleepAnim = celestial,
            fallAnim = celestial,
            climbAnim = celestial,
            jumpAnim = celestial,
            holdAnim = celestial,
            throwAnim = celestial,
            hardLandAnim = celestial,
            recoverAnim = celestial,
            eatAnim = celestial,
            groomAnim = celestial,
            happyAnim = celestial,
            musicAnim = celestial,
            stepAnim = celestial,
            chargingAnim = celestial,
            lowBatteryAnim = celestial,
            deepSleepAnim = celestial,
            proceduralMotion = true,
        )
    }

    private fun familiar() = PetProfile(
        id = "familiar",
        displayName = "Familiar",
        description = "A playful purple cat-spirit.",
        previewResId = R.drawable.ic_pet_idle,
        idleAnim = PetAnimation(resourceFrames(R.drawable.ic_pet_idle), 500),
        walkAnim = PetAnimation(resourceFrames(R.drawable.ic_pet_walk1, R.drawable.ic_pet_walk2), 160),
        runAnim = PetAnimation(resourceFrames(R.drawable.ic_pet_run1, R.drawable.ic_pet_run2, R.drawable.ic_pet_run1, R.drawable.ic_pet_run2), 110),
        sleepAnim = PetAnimation(resourceFrames(R.drawable.ic_pet_sleep, R.drawable.ic_pet_sleep2), 1200),
        fallAnim = PetAnimation(resourceFrames(R.drawable.ic_pet_fall), 100),
        climbAnim = PetAnimation(resourceFrames(R.drawable.ic_pet_climb), 300),
        jumpAnim = PetAnimation(resourceFrames(R.drawable.ic_pet_jump), 100),
        holdAnim = PetAnimation(resourceFrames(R.drawable.ic_pet_jump), 180),
        preferences = FamiliarPreferences(
            favoriteInterests = setOf(FamiliarInterest.PLAY, FamiliarInterest.WALKING),
            favoriteTouch = setOf(TouchInteraction.PET, TouchInteraction.JUGGLE, TouchInteraction.CATCH),
            lessPreferredInterests = setOf(FamiliarInterest.READING),
        ),
        physics = FamiliarPhysicsProfile(mass = 0.85f, restitution = 0.42f, airDrag = 0.58f),
    )

    private fun moonwing() = PetProfile(
        id = "moonwing",
        displayName = "Moonwing",
        description = "A graceful butterfly spirit.",
        previewResId = R.drawable.ic_moonwing_idle,
        idleAnim = PetAnimation(resourceFrames(R.drawable.ic_moonwing_idle), 600),
        walkAnim = PetAnimation(resourceFrames(R.drawable.ic_moonwing_walk1, R.drawable.ic_moonwing_walk2), 200),
        runAnim = PetAnimation(resourceFrames(R.drawable.ic_moonwing_run1, R.drawable.ic_moonwing_run2, R.drawable.ic_moonwing_run1, R.drawable.ic_moonwing_run2), 120),
        sleepAnim = PetAnimation(resourceFrames(R.drawable.ic_moonwing_sleep, R.drawable.ic_moonwing_sleep2), 1400),
        fallAnim = PetAnimation(resourceFrames(R.drawable.ic_moonwing_fall), 100),
        climbAnim = PetAnimation(resourceFrames(R.drawable.ic_moonwing_climb), 250),
        jumpAnim = PetAnimation(resourceFrames(R.drawable.ic_moonwing_jump), 100),
        holdAnim = PetAnimation(resourceFrames(R.drawable.ic_moonwing_jump), 180),
        preferences = FamiliarPreferences(
            favoriteInterests = setOf(FamiliarInterest.MUSIC, FamiliarInterest.NIGHT, FamiliarInterest.SLEEP),
            favoriteTouch = setOf(TouchInteraction.PET),
            lessPreferredTouch = setOf(TouchInteraction.JUGGLE),
        ),
        physics = FamiliarPhysicsProfile(mass = 0.55f, gravityScale = 0.78f, airDrag = 0.82f, restitution = 0.30f),
    )


    /**
     * Third-party CC0 companions from Kenney's Animal Pack Remastered.
     * Their still artwork is paired with the existing state-aware procedural motion
     * until dedicated frame sequences are authored.
     */
    private fun kenneyOwl() = staticAnimalCompanion(
        id = "kenney_owl",
        name = "Owl Spirit",
        description = "A watchful woodland companion from Kenney's CC0 Animal Pack.",
        drawableId = R.drawable.kenney_owl,
        behavior = FamiliarBehaviorProfile(
            sleepWeight = 0.18f, eatWeight = 0.04f, groomWeight = 0.12f,
            happyWeight = 0.08f, walkWeight = 0.43f, runWeight = 0.15f,
            idleDelayMs = 2_000L..4_800L,
        ),
        physics = FamiliarPhysicsProfile(mass = 0.62f, gravityScale = 0.72f, airDrag = 0.84f, restitution = 0.28f),
    )

    private fun kenneyRabbit() = staticAnimalCompanion(
        id = "kenney_rabbit",
        name = "Rabbit Spirit",
        description = "A gentle, quick-footed woodland companion from Kenney's CC0 Animal Pack.",
        drawableId = R.drawable.kenney_rabbit,
        behavior = FamiliarBehaviorProfile(
            sleepWeight = 0.08f, eatWeight = 0.10f, groomWeight = 0.08f,
            happyWeight = 0.14f, walkWeight = 0.34f, runWeight = 0.26f,
            idleDelayMs = 1_200L..3_000L,
        ),
        physics = FamiliarPhysicsProfile(mass = 0.48f, gravityScale = 0.88f, airDrag = 0.72f, restitution = 0.46f),
    )

    private fun kenneyFrog() = staticAnimalCompanion(
        id = "kenney_frog",
        name = "Frog Spirit",
        description = "A cheerful pond companion from Kenney's CC0 Animal Pack.",
        drawableId = R.drawable.kenney_frog,
        behavior = FamiliarBehaviorProfile(
            sleepWeight = 0.12f, eatWeight = 0.07f, groomWeight = 0.05f,
            happyWeight = 0.12f, walkWeight = 0.38f, runWeight = 0.26f,
            idleDelayMs = 1_400L..3_400L,
        ),
        physics = FamiliarPhysicsProfile(mass = 0.70f, gravityScale = 0.82f, airDrag = 0.68f, restitution = 0.58f),
    )

    private fun staticAnimalCompanion(
        id: String,
        name: String,
        description: String,
        drawableId: Int,
        behavior: FamiliarBehaviorProfile,
        physics: FamiliarPhysicsProfile,
    ): PetProfile {
        val still = PetAnimation(resourceFrames(drawableId), 520)
        val moving = PetAnimation(resourceFrames(drawableId), 190)
        val resting = PetAnimation(resourceFrames(drawableId), 900)
        return familiar().copy(
            id = id,
            displayName = name,
            description = description,
            previewResId = drawableId,
            idleAnim = still,
            walkAnim = moving,
            runAnim = moving,
            sleepAnim = resting,
            fallAnim = still,
            climbAnim = moving,
            jumpAnim = still,
            holdAnim = still,
            throwAnim = still,
            hardLandAnim = still,
            recoverAnim = still,
            eatAnim = still,
            groomAnim = still,
            happyAnim = still,
            musicAnim = still,
            stepAnim = moving,
            chargingAnim = resting,
            lowBatteryAnim = resting,
            deepSleepAnim = resting,
            behavior = behavior,
            physics = physics,
            proceduralMotion = true,
        )
    }

    private val emiBehavior = FamiliarBehaviorProfile(
        sleepWeight = 0.04f, eatWeight = 0.05f, groomWeight = 0.03f,
        happyWeight = 0.12f, walkWeight = 0.30f, runWeight = 0.46f,
        idleDelayMs = 900L..2_500L,
    )

    private val kaelaniBehavior = FamiliarBehaviorProfile(
        sleepWeight = 0.10f, eatWeight = 0.08f, groomWeight = 0.14f,
        happyWeight = 0.10f, walkWeight = 0.46f, runWeight = 0.12f,
        idleDelayMs = 1_600L..4_200L,
    )

    private val miraBehavior = FamiliarBehaviorProfile(
        sleepWeight = 0.28f, eatWeight = 0.12f, groomWeight = 0.10f,
        happyWeight = 0.07f, walkWeight = 0.34f, runWeight = 0.09f,
        idleDelayMs = 2_200L..5_500L,
    )

    /** Runtime V2 supplies the animated action strips; this valid still image is the safe fallback. */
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

        return familiar().copy(
            id = "mono_pixel_test",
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
            throwAnim = dash,
            hardLandAnim = hurt,
            eatAnim = idle,
            groomAnim = idle,
            happyAnim = special,
            musicAnim = special,
            stepAnim = run,
            chargingAnim = sleep,
            lowBatteryAnim = sleep,
            deepSleepAnim = sleep,
            // Keep the warrior's sword flourish in the normal autonomous behavior
            // cycle, but reserve dash and hurt for actual throw/impact events.
            recoverAnim = idle,
            behavior = FamiliarBehaviorProfile(
                sleepWeight = 0.10f,
                eatWeight = 0.03f,
                groomWeight = 0.03f,
                happyWeight = 0.20f,
                walkWeight = 0.42f,
                runWeight = 0.22f,
                idleDelayMs = 2_500L..4_500L,
            ),
            physics = FamiliarPhysicsProfile(mass = 0.78f, gravityScale = 0.95f, airDrag = 0.70f, restitution = 0.35f),
        )
    }

    private fun emi() = staticAttendantProfile(
        id = "emi",
        displayName = "Emi",
        description = "Playful tech-royal attendant · kinetic pixel familiar.",
        previewResId = R.drawable.emi_avatar,
        behavior = emiBehavior,
        preferences = FamiliarPreferences(
            favoriteInterests = setOf(FamiliarInterest.PLAY, FamiliarInterest.MUSIC),
            favoriteTouch = setOf(TouchInteraction.BOOP, TouchInteraction.DOUBLE_TAP, TouchInteraction.JUGGLE, TouchInteraction.CATCH),
        ),
        physics = FamiliarPhysicsProfile(mass = 0.72f, gravityScale = 0.90f, airDrag = 0.72f, restitution = 0.42f),
    )

    private fun kaelani() = pixelAtlasProfile(
        id = "kaelani",
        displayName = "Kaelani",
        description = "Graceful bloom attendant · flowing pixel familiar.",
        previewResId = R.drawable.kaelani_avatar,
        atlasResId = R.drawable.kaelani_runtime_pixel_atlas,
        behavior = kaelaniBehavior,
        preferences = FamiliarPreferences(
            favoriteInterests = setOf(FamiliarInterest.MUSIC, FamiliarInterest.NIGHT, FamiliarInterest.PLAY),
            favoriteTouch = setOf(TouchInteraction.PET, TouchInteraction.TAP),
            lessPreferredTouch = setOf(TouchInteraction.JUGGLE),
        ),
        physics = FamiliarPhysicsProfile(mass = 0.68f, gravityScale = 0.82f, airDrag = 0.80f, restitution = 0.30f),
    )

    /** Runtime V2 supplies the animated action strips; this valid still image is the safe fallback. */
    private fun mira() = staticAttendantProfile(
        id = "mira",
        displayName = "Mira",
        description = "Cozy red-haired scholar attendant · bookish pixel familiar.",
        previewResId = R.drawable.mira_avatar,
        behavior = miraBehavior,
        preferences = FamiliarPreferences(
            favoriteInterests = setOf(FamiliarInterest.SLEEP, FamiliarInterest.FOOD, FamiliarInterest.READING),
            favoriteTouch = setOf(TouchInteraction.PET, TouchInteraction.TAP),
            lessPreferredTouch = setOf(TouchInteraction.JUGGLE),
        ),
        physics = FamiliarPhysicsProfile(mass = 0.90f, gravityScale = 1.0f, airDrag = 0.65f, restitution = 0.28f),
    )

    /**
     * Safe static fallback for attendants whose legacy atlas files were truncated.
     * Runtime V2 replaces these still frames with the valid per-action sprite strips.
     */
    private fun staticAttendantProfile(
        id: String,
        displayName: String,
        description: String,
        previewResId: Int,
        behavior: FamiliarBehaviorProfile,
        preferences: FamiliarPreferences,
        physics: FamiliarPhysicsProfile,
    ): PetProfile {
        val still = PetAnimation(resourceFrames(previewResId), 420)
        val moving = PetAnimation(resourceFrames(previewResId), 160)
        val resting = PetAnimation(resourceFrames(previewResId), 1_100)
        return familiar().copy(
            id = id,
            displayName = displayName,
            description = description,
            previewResId = previewResId,
            idleAnim = still,
            walkAnim = moving,
            runAnim = moving,
            sleepAnim = resting,
            fallAnim = still,
            climbAnim = moving,
            jumpAnim = still,
            holdAnim = still,
            throwAnim = still,
            hardLandAnim = still,
            recoverAnim = still,
            eatAnim = still,
            groomAnim = still,
            happyAnim = still,
            musicAnim = still,
            stepAnim = moving,
            chargingAnim = resting,
            lowBatteryAnim = resting,
            deepSleepAnim = resting,
            preferences = preferences,
            physics = physics,
            behavior = behavior,
            proceduralMotion = true,
        )
    }

    private fun pixelAtlasProfile(
        id: String,
        displayName: String,
        description: String,
        previewResId: Int,
        atlasResId: Int,
        behavior: FamiliarBehaviorProfile,
        preferences: FamiliarPreferences,
        physics: FamiliarPhysicsProfile,
    ): PetProfile {
        fun anim(duration: Long, vararg frames: Int) = PetAnimation(
            atlasFrames(atlasResId, *frames, columns = 4, rows = 4),
            duration,
        )

        // Legacy atlas contract: row 1 idle/orientation, row 2 walk, row 3 run, row 4 specials.
        val idle = anim(420, 0, 1)
        val walk = anim(155, 4, 5, 6, 7)
        val run = anim(105, 8, 9, 10, 11)
        val happy = anim(240, 12)
        val startled = anim(140, 13)
        val sleep = anim(1_100, 14)
        val signature = anim(260, 15)

        return PetProfile(
            id = id,
            displayName = displayName,
            description = description,
            previewResId = previewResId,
            idleAnim = idle,
            walkAnim = walk,
            runAnim = run,
            sleepAnim = sleep,
            fallAnim = startled,
            climbAnim = walk,
            jumpAnim = startled,
            holdAnim = startled,
            throwAnim = startled,
            hardLandAnim = startled,
            recoverAnim = idle,
            eatAnim = happy,
            groomAnim = signature,
            happyAnim = happy,
            musicAnim = signature,
            stepAnim = run,
            chargingAnim = sleep,
            lowBatteryAnim = sleep,
            deepSleepAnim = sleep,
            preferences = preferences,
            physics = physics,
            behavior = behavior,
        )
    }

    private fun staticFamiliarProfile(base: PetProfile, spiritResId: Int, formName: String): PetProfile {
        fun motion(duration: Long) = PetAnimation(resourceFrames(spiritResId), duration)
        return base.copy(
            displayName = "${base.displayName} · $formName",
            description = "$formName familiar form · manually selected, never clock-triggered.",
            previewResId = spiritResId,
            idleAnim = motion(420),
            walkAnim = motion(155),
            runAnim = motion(105),
            sleepAnim = motion(1_100),
            fallAnim = motion(120),
            climbAnim = motion(180),
            jumpAnim = motion(120),
            holdAnim = motion(180),
            throwAnim = motion(100),
            hardLandAnim = motion(160),
            recoverAnim = motion(300),
            eatAnim = motion(400),
            groomAnim = motion(380),
            happyAnim = motion(220),
            musicAnim = motion(220),
            stepAnim = motion(120),
            chargingAnim = motion(1_000),
            lowBatteryAnim = motion(900),
            deepSleepAnim = motion(1_300),
            proceduralMotion = true,
        )
    }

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

        return familiar().copy(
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
            holdAnim = jumpLand,
            throwAnim = jumpLand,
            hardLandAnim = jumpLand,
            recoverAnim = happy,
            eatAnim = happy,
            groomAnim = happy,
            happyAnim = happy,
            musicAnim = special.copy(loop = true),
            stepAnim = run,
            chargingAnim = sleep,
            lowBatteryAnim = sleep,
            deepSleepAnim = sleep,
            proceduralMotion = false,
        )
    }

    /** Manifest-driven SpecialCharacter. Its actual animations are loaded independently at runtime. */
    private fun reincarnatedWolf() = familiar().copy(
        id = "reincarnated_wolf",
        displayName = "The Wolf",
        description = "A noble silver-ash spirit wolf with a crimson scarf and a full special animation set.",
        previewResId = R.drawable.special_reincarnatedwolf_avatar,
        physics = FamiliarPhysicsProfile(
            mass = 0.82f,
            gravityScale = 0.92f,
            airDrag = 0.70f,
            restitution = 0.34f,
        ),
        proceduralMotion = false,
    )

    /** Manifest-driven Abby character. Its portrait is generated by the import workflow into drawable-nodpi. */
    private fun abby() = familiar().copy(
        id = "abby",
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

    /** Manifest-driven Red Bouncer. Portrait is generated from its idle sprite by the import workflow. */
    private fun redBouncer() = familiar().copy(
        id = "red_bouncer",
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

    private fun shinobuKocho() = PetProfile(
        id = "shinobu_kocho",
        displayName = "Shinobu Kocho",
        description = "A graceful butterfly swordswoman.",
        previewResId = R.drawable.shinobu_kocho_preview,
        idleAnim = PetAnimation(atlasFrames(R.drawable.shinobu_kocho_atlas, 0, 1), 420),
        walkAnim = PetAnimation(atlasFrames(R.drawable.shinobu_kocho_atlas, 2, 3), 150),
        runAnim = PetAnimation(atlasFrames(R.drawable.shinobu_kocho_atlas, 4, 5), 105),
        sleepAnim = PetAnimation(atlasFrames(R.drawable.shinobu_kocho_atlas, 8, 9), 1100),
        fallAnim = PetAnimation(atlasFrames(R.drawable.shinobu_kocho_atlas, 10), 100),
        climbAnim = PetAnimation(atlasFrames(R.drawable.shinobu_kocho_atlas, 2, 3), 230),
        jumpAnim = PetAnimation(atlasFrames(R.drawable.shinobu_kocho_atlas, 6, 7), 120),
        holdAnim = PetAnimation(atlasFrames(R.drawable.shinobu_kocho_atlas, 7), 180),
        throwAnim = PetAnimation(atlasFrames(R.drawable.shinobu_kocho_atlas, 6, 7), 90),
        preferences = FamiliarPreferences(
            favoriteInterests = setOf(FamiliarInterest.WALKING, FamiliarInterest.READING),
            favoriteTouch = setOf(TouchInteraction.PET, TouchInteraction.CATCH),
        ),
        physics = FamiliarPhysicsProfile(mass = 0.72f, gravityScale = 0.90f, airDrag = 0.72f, restitution = 0.34f),
    )

    private fun shinobuOshino() = PetProfile(
        id = "shinobu_oshino",
        displayName = "Shinobu Oshino",
        description = "A donut-loving vampire familiar.",
        previewResId = R.drawable.shinobu_oshino_preview,
        idleAnim = PetAnimation(atlasFrames(R.drawable.shinobu_oshino_atlas, 0, 1), 450),
        walkAnim = PetAnimation(atlasFrames(R.drawable.shinobu_oshino_atlas, 2, 3), 155),
        runAnim = PetAnimation(atlasFrames(R.drawable.shinobu_oshino_atlas, 4, 5), 105),
        sleepAnim = PetAnimation(atlasFrames(R.drawable.shinobu_oshino_atlas, 8, 9), 1150),
        fallAnim = PetAnimation(atlasFrames(R.drawable.shinobu_oshino_atlas, 10), 100),
        climbAnim = PetAnimation(atlasFrames(R.drawable.shinobu_oshino_atlas, 2, 3), 230),
        jumpAnim = PetAnimation(atlasFrames(R.drawable.shinobu_oshino_atlas, 6, 7), 120),
        holdAnim = PetAnimation(atlasFrames(R.drawable.shinobu_oshino_atlas, 7), 180),
        throwAnim = PetAnimation(atlasFrames(R.drawable.shinobu_oshino_atlas, 6, 7), 90),
        preferences = FamiliarPreferences(
            favoriteInterests = setOf(FamiliarInterest.FOOD, FamiliarInterest.NIGHT, FamiliarInterest.SLEEP),
            favoriteTouch = setOf(TouchInteraction.TAP),
            lessPreferredInterests = setOf(FamiliarInterest.WALKING),
            lessPreferredTouch = setOf(TouchInteraction.JUGGLE),
        ),
        physics = FamiliarPhysicsProfile(mass = 0.95f, gravityScale = 1.02f, airDrag = 0.60f, restitution = 0.38f),
    )
}
