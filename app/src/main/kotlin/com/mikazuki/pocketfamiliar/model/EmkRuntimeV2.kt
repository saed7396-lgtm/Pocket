package com.mikazuki.pocketfamiliar.model

import android.content.Context
import com.mikazuki.pocketfamiliar.pet.animation.PetAnimation
import com.mikazuki.pocketfamiliar.pet.animation.atlasFrames
import com.mikazuki.pocketfamiliar.pet.animation.stripFrames

/**
 * Runtime bridge for the original character-specific EMK action strips.
 *
 * Clean strips are packaged as drawable-nodpi resources and preferred per action.
 * The 4x7 atlas remains a safe fallback for actions whose source strip contains
 * presentation lettering or has not yet been exported (currently Kaelani/Mira
 * jump-land). This keeps all three characters playable if an individual strip
 * is missing or renamed in a future asset pass.
 */
object EmkRuntimeV2 {

    private var appContext: Context? = null

    fun initialize(context: Context) {
        appContext = context.applicationContext
    }

    private data class CharacterSpec(
        val atlasResourceName: String,
        val reactionAction: String,
        val idleMs: Long,
        val walkMs: Long,
        val runMs: Long,
        val jumpLandMs: Long,
        val specialMs: Long,
        val reactionMs: Long,
        val sleepMs: Long,
    )

    private val specs = mapOf(
        "emi" to CharacterSpec(
            atlasResourceName = "emi_runtime_v2_atlas",
            reactionAction = "recover",
            idleMs = 300,
            walkMs = 145,
            runMs = 95,
            jumpLandMs = 120,
            specialMs = 140,
            reactionMs = 180,
            sleepMs = 720,
        ),
        "kaelani" to CharacterSpec(
            atlasResourceName = "kaelani_runtime_v2_atlas",
            reactionAction = "happy",
            idleMs = 360,
            walkMs = 165,
            runMs = 112,
            jumpLandMs = 135,
            specialMs = 175,
            reactionMs = 260,
            sleepMs = 760,
        ),
        "mira" to CharacterSpec(
            atlasResourceName = "mira_runtime_v2_atlas",
            reactionAction = "happy",
            idleMs = 380,
            walkMs = 172,
            runMs = 118,
            jumpLandMs = 138,
            specialMs = 180,
            reactionMs = 275,
            sleepMs = 800,
        ),
    )

    /** Returns null unless the character's fallback atlas is packaged. */
    fun profileOrNull(base: PetProfile): PetProfile? {
        val context = appContext ?: return null
        val spec = specs[base.id] ?: return null
        val resources = context.resources

        @Suppress("DEPRECATION")
        val atlasResId = resources.getIdentifier(
            spec.atlasResourceName,
            "drawable",
            context.packageName,
        )
        if (atlasResId == 0) return null

        fun anim(
            action: String,
            frameCount: Int,
            duration: Long,
            loop: Boolean,
            fallbackFrames: IntArray,
        ): PetAnimation {
            @Suppress("DEPRECATION")
            val stripResId = resources.getIdentifier(
                "${base.id}_anim_${action}",
                "drawable",
                context.packageName,
            )
            val frames = if (stripResId != 0) {
                stripFrames(stripResId, frameCount)
            } else {
                atlasFrames(
                    atlasResId,
                    *fallbackFrames,
                    columns = 4,
                    rows = 7,
                )
            }
            return PetAnimation(frames, duration, loop)
        }

        val idle = anim("idle", 4, spec.idleMs, true, intArrayOf(0, 1, 2, 3))
        val walk = anim("walk", 4, spec.walkMs, true, intArrayOf(4, 5, 6, 7))
        val run = anim("run", 4, spec.runMs, true, intArrayOf(8, 9, 10, 11))
        val jumpLand = anim("jump_land", 4, spec.jumpLandMs, false, intArrayOf(12, 13, 14, 15))
        val special = anim("special", 4, spec.specialMs, false, intArrayOf(16, 17, 18, 19))
        val reaction = anim(spec.reactionAction, 3, spec.reactionMs, false, intArrayOf(20, 21, 22))
        val sleep = anim("sleep", 2, spec.sleepMs, true, intArrayOf(24, 25))

        return base.copy(
            description = when (base.id) {
                "emi" -> "Tech-royal attendant · original multi-action sprite strips."
                "kaelani" -> "Bloom attendant · original multi-action sprite strips."
                "mira" -> "Red-haired scholar attendant · original multi-action sprite strips."
                else -> base.description
            },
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
            recoverAnim = reaction,
            eatAnim = reaction,
            groomAnim = reaction,
            happyAnim = reaction,
            musicAnim = special,
            stepAnim = run,
            chargingAnim = sleep,
            lowBatteryAnim = sleep,
            deepSleepAnim = sleep,
            proceduralMotion = false,
        )
    }
}
