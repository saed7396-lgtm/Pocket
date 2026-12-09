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

/** Builds playlists only from animations that actually exist for that character. */
object MusicAnimationPlaylistFactory {
    private val specialOrders = mapOf(
        "abby" to listOf("dance", "wave", "laugh", "play", "swing", "happy", "curious", "shy", "sit", "eat", "drink", "interact", "push", "special_ability"),
        "red_bouncer" to listOf("dance", "happy", "play", "wave", "laugh", "special_ability", "interact", "curious", "sit", "eat", "drink", "push", "swing"),
    )
    private val builtInOrder = listOf(
        "dance" to "music",
        "happy" to "happy",
        "curious" to "groom",
        "eat" to "eat",
        "interact" to "hold",
        "special_ability" to "throw",
    )

    fun create(profile: PetProfile, special: SpecialCharacterProfile?): List<MusicAnimationCue> {
        if (special != null) {
            val order = specialOrders[special.id.lowercase()]
                ?: specialOrders[profile.id]
                ?: listOf("dance", "happy", "play", "wave", "laugh", "interact", "curious", "special_ability")
            return order.distinct().mapNotNull { category ->
                special.animations[category]?.let { cue(category, it) }
            }
        }
        val animations = mapOf(
            "music" to profile.musicAnim,
            "happy" to profile.happyAnim,
            "groom" to profile.groomAnim,
            "eat" to profile.eatAnim,
            "hold" to profile.holdAnim,
            "throw" to profile.throwAnim,
        )
        val seen = mutableSetOf<PetAnimation>()
        return builtInOrder.mapNotNull { (category, key) ->
            val animation = animations[key] ?: return@mapNotNull null
            if (!seen.add(animation)) return@mapNotNull null
            cue(category, animation)
        }
    }

    private fun cue(category: String, animation: PetAnimation) = MusicAnimationCue(
        category,
        animation.cycleDurationMs.coerceIn(900L, 4_500L),
    )
}
