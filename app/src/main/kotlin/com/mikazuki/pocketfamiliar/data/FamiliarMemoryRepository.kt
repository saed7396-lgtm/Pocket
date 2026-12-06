package com.mikazuki.pocketfamiliar.data

import android.content.Context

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
        store.edit().putStringSet("${familiarId}_memories", current + memoryId).apply()
        return true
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
