package com.mikazuki.pocketfamiliar.model

import android.content.Context
import com.mikazuki.pocketfamiliar.pet.animation.PetAnimation
import com.mikazuki.pocketfamiliar.pet.animation.PetFrame
import com.mikazuki.pocketfamiliar.pet.behavior.PetState
import org.json.JSONObject
import kotlin.random.Random
import kotlin.math.roundToLong

/**
 * Manifest-driven animation set for the independent SpecialCharacter system.
 * Animation names remain data keys, so new categories require no new Kotlin fields.
 */
data class SpecialCharacterProfile(
    val id: String,
    val displayName: String,
    val frameWidth: Int,
    val frameHeight: Int,
    val animations: Map<String, PetAnimation>,
    val idleBehaviorWeights: Map<String, Float>,
    val playbackOrder: List<String>,
)

object SpecialCharacterRepository {
    fun load(context: Context, characterId: String): SpecialCharacterProfile? = runCatching {
        val assetDirectory = "special_characters/${characterId.lowercase()}"
        val manifest = context.assets.open("$assetDirectory/manifest.json").bufferedReader().use { it.readText() }
        val root = JSONObject(manifest)
        require(root.optString("category") == "SpecialCharacter") { "Not a SpecialCharacter manifest" }

        val id = root.getString("character_name")
        val displayName = root.optString("display_name", id)
        val frameWidth = root.optInt("frame_width", 200)
        val frameHeight = root.optInt("frame_height", 200)
        require(frameWidth > 0 && frameHeight > 0)

        val animationJson = root.getJSONObject("animations")
        val animations = linkedMapOf<String, PetAnimation>()
        val keys = animationJson.keys()
        while (keys.hasNext()) {
            val category = keys.next()
            val definition = animationJson.getJSONObject(category)
            val filename = definition.getString("file")
            val frameCount = definition.getInt("frame_count")
            val fps = definition.optDouble("fps", 8.0).toFloat()
            val loop = definition.optBoolean("loop", true)
            require(frameCount > 0 && fps > 0f)
            val path = "$assetDirectory/$filename"
            val frames = (0 until frameCount).map { frame ->
                PetFrame.AssetStrip(path, frame, frameCount)
            }
            animations[category] = PetAnimation(
                frames = frames,
                frameDurationMs = (1_000f / fps).roundToLong().coerceAtLeast(1L),
                loop = loop,
            )
        }

        val weightsJson = root.optJSONObject("personality")
            ?.optJSONObject("idle_behavior_weights") ?: JSONObject()
        val weights = linkedMapOf<String, Float>()
        val weightKeys = weightsJson.keys()
        while (weightKeys.hasNext()) {
            val key = weightKeys.next()
            val value = weightsJson.optDouble(key, 0.0).toFloat()
            if (value > 0f && animations.containsKey(key)) weights[key] = value
        }

        require(animations.containsKey("idle")) { "SpecialCharacter requires an idle animation" }
        val playbackOrder = root.optJSONArray("playback_order")?.let { order ->
            (0 until order.length()).map { order.getString(it) }
        } ?: animations.keys.toList()
        require(playbackOrder.size == playbackOrder.toSet().size && playbackOrder.toSet() == animations.keys) {
            "playback_order must contain every animation category exactly once"
        }
        root.optJSONArray("supported_categories")?.let { supported ->
            val declared = (0 until supported.length()).map { supported.getString(it) }.toSet()
            require(declared == animations.keys) {
                "Supported categories and animation definitions differ: declared=${declared.size}, loaded=${animations.size}"
            }
        }
        SpecialCharacterProfile(id, displayName, frameWidth, frameHeight, animations, weights, playbackOrder)
    }.getOrNull()
}

/** Selects arbitrary manifest categories without changing the legacy PetProfile model. */
class SpecialCharacterAnimationController(
    private val profile: SpecialCharacterProfile,
) {
    fun animation(category: String): PetAnimation? = profile.animations[category]

    fun animationForState(state: PetState): PetAnimation {
        val category = when (state) {
            is PetState.Idle -> "idle"
            is PetState.WalkLeft, is PetState.WalkRight -> "walk"
            is PetState.RunLeft, is PetState.RunRight -> "run"
            is PetState.Sleep, is PetState.DeepSleep -> "sleep"
            is PetState.Falling -> "fall"
            is PetState.Held -> "interact"
            is PetState.Thrown -> "special_ability"
            is PetState.HardLanding -> "land"
            is PetState.Recovering -> "idle"
            is PetState.Eating -> "eat"
            is PetState.Grooming -> "curious"
            is PetState.Happy -> "happy"
            is PetState.Music -> "dance"
            is PetState.StepActivity -> "play"
            is PetState.Charging -> "sit"
            is PetState.LowBattery -> "sad"
            is PetState.ClimbLeft, is PetState.ClimbRight -> "climb"
            is PetState.Jumping -> "jump"
        }
        return profile.animations[category]
            ?: profile.animations["idle"]
            ?: profile.animations.values.first()
    }

    /**
     * Selects a weighted, non-locomotion personality action for Abby's idle
     * scheduler. Movement and sleep categories are driven by real pet states.
     */
    fun nextIdleActionCategory(previousCategory: String? = null): String? {
        val autonomousCategories = setOf(
            "idle_variation", "happy", "sad", "angry", "surprise", "curious",
            "shy", "wave", "dance", "laugh", "confused", "sit", "swing",
            "play", "eat", "drink", "push", "interact", "special_ability",
        )
        val available = profile.idleBehaviorWeights.entries
            .filter { it.key in autonomousCategories && it.value > 0f && profile.animations.containsKey(it.key) }
        if (available.isEmpty()) return null
        val varied = if (available.size > 1 && previousCategory != null) {
            available.filter { it.key != previousCategory }.ifEmpty { available }
        } else available
        val total = varied.sumOf { it.value.toDouble() }.toFloat()
        if (total <= 0f) return null

        var cursor = Random.nextFloat() * total
        for ((category, weight) in varied) {
            cursor -= weight
            if (cursor <= 0f) return category
        }
        return varied.last().key
    }
}


/**
 * Per-character ordered playback cursor. Locomotion clips are deliberately
 * excluded: physics/state transitions own those animations.
 */
class SpecialCharacterPlaybackEngine(profile: SpecialCharacterProfile) {
    private val playlist = profile.playbackOrder.filterNot { it in MOVEMENT_CATEGORIES }
    private var cursor = 0

    fun currentCategory(): String? = playlist.getOrNull(cursor)

    fun currentAnimation(): PetAnimation? = currentCategory()?.let(profileAnimations::get)

    fun advance() {
        if (playlist.isNotEmpty()) cursor = (cursor + 1) % playlist.size
    }

    companion object {
        private val MOVEMENT_CATEGORIES = setOf(
            "walk", "run", "jump", "fall", "land",
            "climb", "climb_idle", "ceiling_crawl",
        )
    }

    private val profileAnimations = profile.animations
}
