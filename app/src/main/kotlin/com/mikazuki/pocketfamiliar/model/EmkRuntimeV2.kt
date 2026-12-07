package com.mikazuki.pocketfamiliar.model

import android.content.Context
import com.mikazuki.pocketfamiliar.pet.animation.PetAnimation
import com.mikazuki.pocketfamiliar.pet.animation.stripFrames

/**
 * Runtime bridge for the original character-specific EMK action strips.
 *
 * Clean strips are packaged as drawable-nodpi resources and preferred per action.
 * The clean horizontal action strips are self-contained. If an optional action
 * strip is absent, the character's idle strip is used as a graceful fallback.
 * This avoids depending on legacy PNG atlases that fail Android resource compilation.
 */
object EmkRuntimeV2 {

    private var appContext: Context? = null

    fun initialize(context: Context) {
        appContext = context.applicationContext
    }

    private data class CharacterSpec(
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

    /** Returns null only when the base profile or required idle strip is unavailable. */
    fun profileOrNull(base: PetProfile): PetProfile? {
        val context = appContext ?: return null
        val spec = specs[base.id] ?: return null
        val resources = context.resources

        fun strip(
            action: String,
            frameCount: Int,
        ): List<com.mikazuki.pocketfamiliar.pet.animation.PetFrame>? {
            @Suppress("DEPRECATION")
            val resId = resources.getIdentifier(
                "${base.id}_anim_${action}",
                "drawable",
                context.packageName,
            )
            return if (resId != 0) stripFrames(resId, frameCount) else null
        }

        val idleFrames = strip("idle", 4) ?: return null

        fun anim(
            action: String,
            frameCount: Int,
            duration: Long,
            loop: Boolean,
        ): PetAnimation {
            val frames = strip(action, frameCount) ?: idleFrames
            return PetAnimation(frames, duration, loop)
        }

        val idle = anim("idle", 4, spec.idleMs, true)
        val walk = anim("walk", 4, spec.walkMs, true)
        val run = anim("run", 4, spec.runMs, true)
        val jumpLand = anim("jump_land", 4, spec.jumpLandMs, false)
        val special = anim("special", 4, spec.specialMs, false)
        val music = PetAnimation(
            frames = strip("special", 4) ?: idleFrames,
            frameDurationMs = spec.specialMs,
            loop = true,
        )
        val reaction = anim(spec.reactionAction, 3, spec.reactionMs, false)
        val sleep = anim("sleep", 2, spec.sleepMs, true)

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
            musicAnim = music,
            stepAnim = run,
            chargingAnim = sleep,
            lowBatteryAnim = sleep,
            deepSleepAnim = sleep,
            proceduralMotion = false,
        )
    }
}
