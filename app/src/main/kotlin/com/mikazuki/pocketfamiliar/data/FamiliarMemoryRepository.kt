package com.mikazuki.pocketfamiliar.data

import android.content.Context

data class FamiliarMemoryEntry(
    val id: String,
    val title: String,
    val discoveredAt: Long,
    val category: String = "Discovery",
    val description: String = "A moment worth remembering.",
)

/**
 * Small, local discovery journal. Memories are keyed per familiar and are
 * intentionally independent of XP so a repeated action cannot farm them.
 */
class FamiliarMemoryRepository(context: Context) {
    private val store = context.getSharedPreferences("familiar_memories", Context.MODE_PRIVATE)

    fun memoryIds(familiarId: String): Set<String> =
        store.getStringSet("${familiarId}_memories", emptySet())?.toSet() ?: emptySet()

    fun discover(familiarId: String, memoryId: String): Boolean {
        val current = memoryIds(familiarId)
        if (memoryId in current) return false
        store.edit()
            .putStringSet("${familiarId}_memories", current + memoryId)
            .putLong("${familiarId}_memory_at_${memoryId}", System.currentTimeMillis())
            .apply()
        return true
    }

    fun memoryEntries(familiarId: String): List<FamiliarMemoryEntry> =
        memoryIds(familiarId).map { id ->
            FamiliarMemoryEntry(
                id = id,
                title = titleFor(id),
                discoveredAt = store.getLong("${familiarId}_memory_at_${id}", 0L),
                category = categoryFor(id),
                description = descriptionFor(id),
            )
        }.sortedByDescending { it.discoveredAt }

    private fun categoryFor(id: String): String = when {
        id.startsWith("bond_") -> "Bond"
        id.startsWith("play_") -> "Play"
        id.startsWith("gift_") -> "Gifts"
        id.startsWith("achievement_") -> "Achievement"
        id.startsWith("memory_") -> "Story"
        id.contains("form") -> "Discovery"
        id == "walk_together" -> "Adventure"
        id == "music_first" -> "Music"
        else -> "Discovery"
    }

    private fun descriptionFor(id: String): String = when (id) {
        "bond_first" -> "Your familiar began to recognize you as someone special."
        "bond_trust" -> "Time and care turned a new connection into trust."
        "bond_devotion" -> "A lasting bond has grown through every shared moment."
        "play_first" -> "You shared your first playful moment together."
        "play_mastery" -> "Your familiar has learned to make play a shared language."
        "gift_first" -> "A thoughtful gift became part of your shared story."
        "gift_language" -> "Repeated gifts have become a language of their own."
        "walk_together" -> "A thousand steps became a small adventure together."
        "music_first" -> "Your familiar heard music playing and shared the moment."
        "memory_signal_fragment_00" -> "The first fragment of a forgotten signal was recovered."
        "memory_seraphi_restored" -> "A hidden truth about Seraphi was brought back to light."
        "day_form_seen" -> "You witnessed your familiar's daylight form."
        "night_form_seen" -> "You discovered the spirit that appears after dark."
        "achievement_first" -> "Your first achievement became a permanent memory."
        "achievement_collection" -> "A growing collection of achievements marks your progress."
        else -> "This discovery has been added to your familiar's personal history."
    }

    private fun titleFor(id: String): String = when (id) {
        "bond_first" -> "A bond begins"
        "bond_trust" -> "Trust earned"
        "bond_devotion" -> "A devoted heart"
        "play_first" -> "First play together"
        "play_mastery" -> "Playful mastery"
        "gift_first" -> "A first gift"
        "gift_language" -> "The language of gifts"
        "walk_together" -> "A thousand steps together"
        "music_first" -> "A song shared"
        "memory_signal_fragment_00" -> "Signal Fragment 00"
        "memory_seraphi_restored" -> "Seraphi's True Name"
        "day_form_seen" -> "Daylight form discovered"
        "night_form_seen" -> "Night spirit discovered"
        "achievement_first" -> "First achievement"
        "achievement_collection" -> "Achievement collection"
        else -> id.removePrefix("achievement_").replace('_', ' ').replaceFirstChar { it.uppercase() }
    }

    fun discoverMilestones(familiarId: String, bondLevel: Int, playLevel: Int, giftsGiven: Int, lifetimeSteps: Int) {
        if (bondLevel >= 2) discover(familiarId, "bond_first")
        if (bondLevel >= 5) discover(familiarId, "bond_trust")
        if (bondLevel >= 10) discover(familiarId, "bond_devotion")
        if (playLevel >= 2) discover(familiarId, "play_first")
        if (playLevel >= 5) discover(familiarId, "play_mastery")
        if (giftsGiven >= 1) discover(familiarId, "gift_first")
        if (giftsGiven >= 3) discover(familiarId, "gift_language")
        if (lifetimeSteps >= 1_000) discover(familiarId, "walk_together")
    }

    fun memoryCount(familiarId: String): Int = memoryIds(familiarId).size
}
