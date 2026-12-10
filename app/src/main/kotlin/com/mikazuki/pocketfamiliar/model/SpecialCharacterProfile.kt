package com.mikazuki.pocketfamiliar.model

import android.content.Context
import android.util.Log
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
    /** Optional manifest-authored music sequence. Empty uses the shared default order. */
    val musicAnimationOrder: List<String> = emptyList(),
    val musicPerformanceStyle: MusicPerformanceStyle = MusicPerformanceStyle.PLAYFUL,
    val musicAnimationRoles: Map<String, MusicAnimationRole> = emptyMap(),
    /** Enables the occasional autonomous mid-screen jump behavior for authored characters. */
    val autonomousHighJumpEnabled: Boolean = false,
)

object SpecialCharacterRepository {
    private const val TAG = "SpecialCharacterRepository"

    fun load(context: Context, characterId: String): SpecialCharacterProfile? = runCatching {
        val assetDirectory = "special_characters/${characterId.lowercase()}"
        val manifest = context.assets.open("$assetDirectory/manifest.json").bufferedReader().use { it.readText() }
        val root = JSONObject(manifest)
        require(root.optString("category") == "SpecialCharacter") { "Not a SpecialCharacter manifest" }

        val id = root.getString("character_name")
        require(id.equals(characterId, ignoreCase = true)) { "Manifest ID '$id' does not match requested character '$characterId'" }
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
            require(filename.endsWith(".png", ignoreCase = true) && filename == filename.substringAfterLast('/') && filename.indexOf(92.toChar()) < 0 && ".." !in filename) {
                "Invalid animation asset filename '$filename' in category '$category'"
            }
            val frameCount = definition.getInt("frame_count")
            val fps = definition.optDouble("fps", 8.0).toFloat()
            val loopValue = definition.opt("loop")
            require(loopValue == null || loopValue is Boolean) { "Invalid loop flag in category '$category'" }
            val loop = loopValue as? Boolean ?: true
            require(frameCount > 0 && fps.isFinite() && fps > 0f)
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
            if (value.isFinite() && value > 0f && animations.containsKey(key)) weights[key] = value
        }

        require(animations.containsKey("idle")) { "SpecialCharacter requires an idle animation" }
        root.optJSONArray("supported_categories")?.let { declared ->
            val names = (0 until declared.length()).map { declared.getString(it) }
            require(names.size == animations.size && names.toSet() == animations.keys) {
                "supported_categories does not match the animations object"
            }
        }
        val musicOrderJson = root.optJSONArray("music_animation_order")
        val musicOrder = if (musicOrderJson == null) emptyList() else
            (0 until musicOrderJson.length()).mapNotNull { index ->
                musicOrderJson.optString(index).takeIf { it.isNotBlank() && animations.containsKey(it) }
            }.distinct()

        val behaviorJson = root.optJSONObject("behaviors")
        val autonomousHighJumpEnabled = behaviorJson?.optBoolean("autonomous_high_jump", false) == true

        val musicStyle = MusicPerformanceStyle.fromManifest(root.optString("music_performance_style", "playful"))
        val rolesJson = root.optJSONObject("music_animation_roles") ?: JSONObject()
        val roles = linkedMapOf<String, MusicAnimationRole>()
        val roleKeys = rolesJson.keys()
        while (roleKeys.hasNext()) {
            val key = roleKeys.next()
            val role = runCatching { MusicAnimationRole.valueOf(rolesJson.optString(key).uppercase()) }.getOrNull()
            if (role != null && animations.containsKey(key)) roles[key] = role
        }

        SpecialCharacterProfile(id, displayName, frameWidth, frameHeight, animations, weights, musicOrder, musicStyle, roles, autonomousHighJumpEnabled)
    }.onFailure { error ->
        Log.e(TAG, "Failed to load special character '$characterId' manifest or animation metadata", error)
    }.getOrNull()
}


/** Declarative mapping from existing touch events to optional manifest categories. */
object SpecialCharacterInteractionCategories {
    private val categories = mapOf(
        TouchInteraction.PET to listOf("happy"),
        TouchInteraction.TAP to listOf("curious"),
        TouchInteraction.DOUBLE_TAP to listOf("wave"),
        TouchInteraction.BOOP to listOf("surprise"),
        TouchInteraction.TICKLE to listOf("laugh"),
        TouchInteraction.THROW to listOf("special_ability"),
        TouchInteraction.JUGGLE to listOf("special_ability"),
        TouchInteraction.CATCH to listOf("interact"),
    )

    private val abbyTouchCategories = mapOf(
        TouchInteraction.PET to listOf("happy", "shy"),
        TouchInteraction.TAP to listOf("curious", "confused"),
        TouchInteraction.DOUBLE_TAP to listOf("wave", "shy"),
        TouchInteraction.BOOP to listOf("surprise", "angry"),
        TouchInteraction.TICKLE to listOf("laugh", "angry"),
    )
    private val touchCursors = mutableMapOf<String, Int>()

    private val sonicTouchCategories = mapOf(
        TouchInteraction.PET to listOf("happy", "curious", "interact"),
        TouchInteraction.TAP to listOf("curious", "confused", "interact"),
        TouchInteraction.DOUBLE_TAP to listOf("wave", "surprise", "interact"),
        TouchInteraction.BOOP to listOf("surprise", "angry", "interact"),
        TouchInteraction.TICKLE to listOf("laugh", "angry", "interact"),
        TouchInteraction.THROW to listOf("special_ability", "interact"),
        TouchInteraction.JUGGLE to listOf("special_ability", "play", "interact"),
        TouchInteraction.CATCH to listOf("interact", "happy"),
    )

    private val redBouncerTouchCategories = mapOf(
        TouchInteraction.PET to listOf("happy", "shy", "interact"),
        TouchInteraction.TAP to listOf("curious", "confused", "interact"),
        TouchInteraction.DOUBLE_TAP to listOf("surprise", "wave", "interact"),
        // A boop should visibly compress/rebound the ball when that authored
        // reaction exists; emotional alternatives remain available afterward.
        TouchInteraction.BOOP to listOf("bounce", "surprise", "angry", "interact"),
        TouchInteraction.TICKLE to listOf("laugh", "happy", "interact"),
        TouchInteraction.THROW to listOf("special_ability", "interact"),
        TouchInteraction.JUGGLE to listOf("special_ability", "bounce", "play", "interact"),
        TouchInteraction.CATCH to listOf("interact", "happy"),
    )

    /** Rotate authored alternatives so repeated gestures can reach every available reaction. */
    fun candidatesForInteraction(interaction: TouchInteraction): List<String> {
        val options = abbyTouchCategories[interaction] ?: forInteraction(interaction)
        return rotateCandidates("abby:$interaction", options)
    }

    /**
     * Character-aware touch routing for manifest-driven packs.
     * Candidate lists are filtered against the loaded manifest, so absent art is
     * never requested and the caller can safely fall back to interact/idle.
     */
    fun candidatesForInteraction(
        interaction: TouchInteraction,
        profile: SpecialCharacterProfile,
    ): List<String> {
        val preferred = when (profile.id.lowercase()) {
            "abby" -> abbyTouchCategories[interaction] ?: forInteraction(interaction)
            "sonic" -> sonicTouchCategories[interaction] ?: forInteraction(interaction)
            "red_bouncer" -> redBouncerTouchCategories[interaction] ?: forInteraction(interaction)
            else -> forInteraction(interaction)
        }
        val available = preferred.filter(profile.animations::containsKey)
        return rotateCandidates(profile.id.lowercase() + ":" + interaction, available)
    }

    private fun rotateCandidates(key: String, options: List<String>): List<String> {
        if (options.size < 2) return options
        val start = touchCursors[key] ?: 0
        touchCursors[key] = (start + 1) % options.size
        return options.drop(start) + options.take(start)
    }

    fun forInteraction(interaction: TouchInteraction): List<String> =
        categories[interaction] ?: listOf("interact")
}

/** Selects arbitrary manifest categories without changing the legacy PetProfile model. */
class SpecialCharacterAnimationController(
    private val profile: SpecialCharacterProfile,
) {
    fun animation(category: String): PetAnimation? = profile.animations[category]

    /** Preserve the manifest-authored loop flag unless a caller explicitly overrides it. */
    fun animationForPlayback(category: String, loopOverride: Boolean? = null): PetAnimation? =
        profile.animations[category]?.let { animation ->
            if (loopOverride == null) animation else animation.copy(loop = loopOverride)
        }

    // The legacy format is exactly the seven authored action strips. Any
    // additional manifest category opts into the extensible state map, including
    // categories introduced by future packs that this app does not know by name.
    private val sevenActionCategories = setOf(
        "idle", "walk", "run", "jump", "fall", "special_ability", "land",
    )
    private val isExtendedPack = profile.animations.keys.any { it !in sevenActionCategories }
    private var lastIdleCategory: String? = null

    fun animationForState(state: PetState): PetAnimation {
        val category = if (isExtendedPack) extendedCategoryForState(state) else sevenActionCategoryForState(state)
        val movementFallback = when (state) {
            is PetState.ClimbLeft, is PetState.ClimbRight,
            is PetState.CeilingCrawlLeft, is PetState.CeilingCrawlRight ->
                profile.animations["climb"] ?: profile.animations["walk"]
            else -> null
        }
        return profile.animations[category]
            ?: movementFallback
            ?: profile.animations["idle"]
            ?: profile.animations.values.first()
    }

    /** Seven-action packs only use authored actions with a direct physical meaning. */
    private fun sevenActionCategoryForState(state: PetState): String = when (state) {
        is PetState.Idle -> "idle"
        is PetState.WalkLeft, is PetState.WalkRight -> "walk"
        is PetState.RunLeft, is PetState.RunRight -> "run"
        is PetState.Sleep, is PetState.DeepSleep -> "sleep"
        is PetState.Falling -> "fall"
        is PetState.Held -> "idle"
        is PetState.Thrown -> "special_ability"
        is PetState.HardLanding -> "land"
        is PetState.Recovering -> "idle"
        is PetState.Eating, is PetState.Grooming, is PetState.Happy -> "idle"
        is PetState.Music, is PetState.StepActivity -> "idle"
        is PetState.Charging, is PetState.LowBattery -> "idle"
        is PetState.ClimbLeft, is PetState.ClimbRight,
        is PetState.CeilingCrawlLeft, is PetState.CeilingCrawlRight -> "walk"
        is PetState.Jumping -> "jump"
    }

    /** Thirty-category packs have explicit emotional, environmental, and activity actions. */
    private fun extendedCategoryForState(state: PetState): String = when (state) {
        is PetState.Idle -> chooseIdleCategory()
        is PetState.WalkLeft, is PetState.WalkRight -> "walk"
        is PetState.RunLeft, is PetState.RunRight -> "run"
        is PetState.Sleep, is PetState.DeepSleep -> "sleep"
        is PetState.Falling -> "fall"
        is PetState.Held -> "interact"
        is PetState.Thrown -> "special_ability"
        is PetState.HardLanding -> "land"
        is PetState.Recovering -> {
            // These two characters have a confused recovery strip in their
            // extended packs. Keep other characters' recovery neutral.
            if (profile.id.lowercase() in setOf("sonic", "red_bouncer")) {
                chooseAvailableCategory(listOf("confused", "idle"))
            } else "idle"
        }
        is PetState.Eating -> chooseAvailableCategory(listOf("eat", "drink"))
        is PetState.Grooming -> chooseAvailableCategory(listOf("groom", "idle_variation"))
        is PetState.Happy -> "happy"
        is PetState.Music -> "dance"
        is PetState.StepActivity -> "play"
        // Battery charging is not proof that a chair or seat exists.
        is PetState.Charging -> "idle_variation"
        is PetState.LowBattery -> "sad"
        is PetState.ClimbLeft, is PetState.ClimbRight -> "climb"
        is PetState.CeilingCrawlLeft, is PetState.CeilingCrawlRight -> "ceiling_crawl"
        is PetState.Jumping -> "jump"
    }

    private fun chooseAvailableCategory(categories: List<String>): String =
        categories.firstOrNull(profile.animations::containsKey) ?: categories.first()

    private fun chooseIdleCategory(): String {
        // Idle selection is not a generic reaction lottery. Only neutral
        // resting poses may be selected without an event or activity context.
        // Sitting needs a seat/position context; the idle scheduler has none.
        val idleSafeCategories = setOf("idle", "idle_variation")
        val available = profile.idleBehaviorWeights.entries
            .filter { entry ->
                entry.key in idleSafeCategories &&
                    entry.value > 0f &&
                    profile.animations[entry.key]?.loop == true
            }
        if (available.isEmpty()) return "idle"
        // Avoid an immediate repeat when multiple neutral idle poses exist.
        // This adds variety without allowing emotional/action categories into idle.
        val candidates = if (available.size > 1) {
            available.filterNot { it.key == lastIdleCategory }.ifEmpty { available }
        } else available
        val total = candidates.sumOf { it.value.toDouble() }.toFloat()
        if (total <= 0f) return "idle"

        var cursor = Random.nextFloat() * total
        for ((category, weight) in candidates) {
            cursor -= weight
            if (cursor <= 0f) {
                lastIdleCategory = category
                return category
            }
        }
        return candidates.last().key.also { lastIdleCategory = it }
    }
}
