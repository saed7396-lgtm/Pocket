package com.mikazuki.pocketfamiliar.model

import com.mikazuki.pocketfamiliar.pet.animation.PetAnimation
import kotlin.random.Random

enum class MusicAnimationRole { GROOVE, ACCENT, PLAYFUL }

enum class MusicPerformanceStyle(
    val grooveSteps: Int,
    val pauseMs: LongRange,
    val durationScale: ClosedFloatingPointRange<Float>,
) {
    CALM(1, 900L..1_500L, 1.00f..1.06f),
    PLAYFUL(2, 550L..1_000L, 1.00f..1.10f),
    ENERGETIC(3, 250L..600L, 1.00f..1.08f);

    companion object {
        fun fromManifest(value: String?): MusicPerformanceStyle =
            values().firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: PLAYFUL
    }
}

data class MusicAnimationCue(
    val category: String,
    val durationMs: Long,
    val role: MusicAnimationRole = MusicAnimationRole.ACCENT,
    val pauseAfterMs: Long = 0L,
    val endsPhrase: Boolean = false,
)

/** Builds short performance phrases rather than replaying a fixed queue. */
class MusicAnimationDirector(private val random: Random = Random.Default) {
    private data class PerformanceState(
        var phraseStep: Int = 0,
        var phraseGrooveSteps: Int? = null,
        var completedCues: Int = 0,
        val recentCategories: MutableList<String> = mutableListOf(),
        var pendingCue: MusicAnimationCue? = null,
    )

    private val performances = mutableMapOf<String, PerformanceState>()

    fun peek(
        characterId: String,
        playlist: List<MusicAnimationCue>,
        style: MusicPerformanceStyle = MusicPerformanceStyle.PLAYFUL,
    ): MusicAnimationCue? {
        if (playlist.isEmpty()) return null
        val state = performances.getOrPut(characterId) { PerformanceState() }
        state.pendingCue?.let { return it }
        val groove = playlist.filter { it.role == MusicAnimationRole.GROOVE }
        val accents = playlist.filter { it.role != MusicAnimationRole.GROOVE }
        val grooveSteps = state.phraseGrooveSteps ?: (if (groove.isEmpty()) 0 else minOf(style.grooveSteps, groove.size))
            .also { state.phraseGrooveSteps = it }
        // If a pack has no accent actions, finish after its groove actions rather
        // than replaying a groove animation as a fake accent.
        val phraseLength = grooveSteps + if (accents.isNotEmpty()) 1 else 0
        val targetPool = if (state.phraseStep < grooveSteps) groove else accents.ifEmpty { groove }
        val freshPool = targetPool.filterNot { it.category in state.recentCategories }
        val candidates = freshPool.ifEmpty { targetPool }
        val selected = candidates[random.nextInt(candidates.size)]
        val scale = style.durationScale.start +
            random.nextFloat() * (style.durationScale.endInclusive - style.durationScale.start)
        val duration = (selected.durationMs * scale).toLong().coerceIn(700L, 5_000L)
        val endsPhrase = state.phraseStep == phraseLength - 1
        // Every cue gets a small neutral breath. Phrase endings get a longer
        // pause, but the director still remembers where it was in the phrase.
        val pause = if (endsPhrase) {
            random.nextLong(style.pauseMs.first, style.pauseMs.last + 1L)
        } else {
            random.nextLong(220L, 361L)
        }
        return selected.copy(durationMs = duration, pauseAfterMs = pause, endsPhrase = endsPhrase)
            .also { state.pendingCue = it }
    }

    /** Advance only after the overlay accepted the cue, so interruptions never skip actions. */
    fun advance(characterId: String, playlist: List<MusicAnimationCue>) {
        if (playlist.isEmpty()) return
        val state = performances[characterId] ?: return
        val played = state.pendingCue ?: return
        state.recentCategories += played.category
        while (state.recentCategories.size > 2) state.recentCategories.removeAt(0)
        state.completedCues += 1
        if (played.endsPhrase) {
            state.phraseStep = 0
            state.phraseGrooveSteps = null
        } else {
            state.phraseStep += 1
        }
        state.pendingCue = null
    }

    fun next(
        characterId: String,
        playlist: List<MusicAnimationCue>,
        style: MusicPerformanceStyle = MusicPerformanceStyle.PLAYFUL,
    ): MusicAnimationCue? = peek(characterId, playlist, style)?.also { advance(characterId, playlist) }

    fun currentIndex(characterId: String): Int = performances[characterId]?.completedCues ?: 0
}

/** Builds available cues from character data; future packs need no Kotlin registration. */
object MusicAnimationPlaylistFactory {
    // Music is a deliberate performance context, not a reason to play every
    // expressive action. Environmental actions (swing/climb), emotions, social
    // reactions and abilities require their own triggers.
    private val defaultSpecialOrder = listOf("dance", "play")
    private val redBouncerDefaultOrder = listOf("bounce", "play", "dance")
    private val musicSafeCategories = setOf("dance", "play", "groove", "bounce", "sway")

    fun create(profile: PetProfile, special: SpecialCharacterProfile?): List<MusicAnimationCue> {
        if (special != null) {
            // Red Bouncer's identity is built around elastic movement. Prefer
            // its authored bounce strip during music, but only when that strip
            // actually exists. The remaining categories are safe fallbacks.
            val isRedBouncer = special.id.equals("red_bouncer", ignoreCase = true)
            val order = if (isRedBouncer) {
                // Keep the character's bounce identity first even when the
                // manifest supplies an explicit sequence. Preserve all other
                // authored choices after the preferred bounce/play/dance set.
                (redBouncerDefaultOrder + special.musicAnimationOrder).distinct()
            } else {
                special.musicAnimationOrder.ifEmpty { defaultSpecialOrder }
            }
            return order.asSequence()
                .map { it.lowercase() }
                .filter { it in musicSafeCategories }
                .distinct()
                .mapNotNull { category ->
                    special.animations[category]?.let { cue(category, it, special.musicAnimationRoles[category]) }
                }
                .toList()
        }
        val animations = mapOf(
            "dance" to profile.musicAnim,
            "happy" to profile.happyAnim,
            "curious" to profile.groomAnim,
            "interact" to profile.holdAnim,
            "special_ability" to profile.throwAnim,
        )
        val seen = mutableSetOf<PetAnimation>()
        return profile.musicAnimationOrder.asSequence()
            .map { it.lowercase() }
            .filter { it in musicSafeCategories }
            .distinct()
            .mapNotNull { category ->
            val animation = animations[category] ?: return@mapNotNull null
            if (!seen.add(animation)) return@mapNotNull null
            cue(category, animation, profile.musicAnimationRoles[category])
        }.toList()
    }

    private fun cue(category: String, animation: PetAnimation, overrideRole: MusicAnimationRole? = null) =
        MusicAnimationCue(
            category = category,
            durationMs = animation.cycleDurationMs.coerceIn(900L, 4_500L),
            role = overrideRole ?: defaultRole(category),
        )

    private fun defaultRole(category: String): MusicAnimationRole = when (category.lowercase()) {
        "dance", "swing", "play", "groove", "bounce", "sway" -> MusicAnimationRole.GROOVE
        "interact", "push", "special_ability" -> MusicAnimationRole.PLAYFUL
        else -> MusicAnimationRole.ACCENT
    }
}
