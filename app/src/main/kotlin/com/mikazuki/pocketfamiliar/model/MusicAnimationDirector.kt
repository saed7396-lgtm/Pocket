package com.mikazuki.pocketfamiliar.model

import com.mikazuki.pocketfamiliar.pet.animation.PetAnimation

data class MusicAnimationCue(val category: String, val durationMs: Long)

/** Keeps a separate ordered-playlist cursor for every familiar ID. */
class MusicAnimationDirector {
    private val cursors = mutableMapOf<String, Int>()

    fun peek(characterId: String, playlist: List<MusicAnimationCue>): MusicAnimationCue? {
        if (playlist.isEmpty()) return null
        val cursor = cursors[characterId] ?: 0
        return playlist[cursor % playlist.size]
    }

    fun advance(characterId: String, playlist: List<MusicAnimationCue>) {
        if (playlist.isEmpty()) return
        val cursor = cursors[characterId] ?: 0
        cursors[characterId] = (cursor + 1) % playlist.size
    }

    fun next(characterId: String, playlist: List<MusicAnimationCue>): MusicAnimationCue? =
        peek(characterId, playlist)?.also { advance(characterId, playlist) }

    fun currentIndex(characterId: String): Int = cursors[characterId] ?: 0
}

/**
 * Builds playlists from character profile data. New manifest-based characters
 * need no Kotlin registration: they inherit the shared default order or declare
 * "music_animation_order" in their manifest.
 */
object MusicAnimationPlaylistFactory {
    private val defaultSpecialOrder = listOf(
        "dance", "happy", "play", "wave", "laugh", "swing", "curious", "shy",
        "sit", "eat", "drink", "interact", "push", "special_ability",
        "surprise", "confused", "angry", "sad", "idle_variation",
    )

    fun create(profile: PetProfile, special: SpecialCharacterProfile?): List<MusicAnimationCue> {
        if (special != null) {
            val order = special.musicAnimationOrder.ifEmpty { defaultSpecialOrder }
            return order.distinct().mapNotNull { category ->
                special.animations[category]?.let { cue(category, it) }
            }
        }

        val animations = mapOf(
            "dance" to profile.musicAnim,
            "happy" to profile.happyAnim,
            "curious" to profile.groomAnim,
            "eat" to profile.eatAnim,
            "interact" to profile.holdAnim,
            "special_ability" to profile.throwAnim,
        )
        val seen = mutableSetOf<PetAnimation>()
        return profile.musicAnimationOrder.distinct().mapNotNull { category ->
            val animation = animations[category] ?: return@mapNotNull null
            if (!seen.add(animation)) return@mapNotNull null
            cue(category, animation)
        }
    }

    private fun cue(category: String, animation: PetAnimation) = MusicAnimationCue(
        category,
        animation.cycleDurationMs.coerceIn(900L, 4_500L),
    )
}
