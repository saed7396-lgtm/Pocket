package com.mikazuki.pocketfamiliar.data

import android.content.Context
import com.mikazuki.pocketfamiliar.model.FamiliarProgress
import com.mikazuki.pocketfamiliar.model.FamiliarReward

class FamiliarProgressRepository(context: Context) {
    private val store = context.getSharedPreferences("familiar_progress", Context.MODE_PRIVATE)
    private val gameplayStore = context.getSharedPreferences("familiar_gameplay", Context.MODE_PRIVATE)
    private val memories = FamiliarMemoryRepository(context)

    fun load(id: String): FamiliarProgress = FamiliarProgress(
        familiarId = id,
        bondXp = store.getInt("${id}_bond", 0),
        playXp = store.getInt("${id}_play", 0),
        charms = store.getInt("${id}_charms", 0),
        lifetimeSteps = store.getInt("${id}_steps", 0),
        bestJuggleCombo = store.getInt("${id}_juggle", 0),
        giftsGiven = gameplayStore.getInt("${id}_gifts", 0),
        unlockedAchievements = gameplayStore.getStringSet("${id}_achievements", emptySet())?.toSet() ?: emptySet(),
    )

    fun addReward(id: String, reward: FamiliarReward): FamiliarProgress {
        val current = load(id)
        val next = current.copy(
            // XP remains readable in old saves but no longer changes.
            bondXp = current.bondXp,
            playXp = current.playXp,
            charms = current.charms + reward.charms,
        )
        save(next)
        memories.discoverMilestones(id, next.giftsGiven, next.lifetimeSteps)
        return next
    }

    fun addSteps(id: String, amount: Int): FamiliarProgress {
        val current = load(id)
        val next = current.copy(lifetimeSteps = current.lifetimeSteps + amount.coerceAtLeast(0))
        save(next)
        memories.discoverMilestones(id, next.bondLevel, next.playLevel, 0, next.lifetimeSteps)
        return next
    }

    fun recordJuggle(id: String, combo: Int): FamiliarProgress {
        val current = load(id)
        if (combo <= current.bestJuggleCombo) return current
        val next = current.copy(bestJuggleCombo = combo)
        save(next)
        if (next.bestJuggleCombo >= 5) memories.discover(id, "play_mastery")
        return next
    }

    fun memoryIds(id: String): Set<String> = memories.memoryIds(id)

    private fun save(value: FamiliarProgress) {
        store.edit()
            .putInt("${value.familiarId}_bond", value.bondXp)
            .putInt("${value.familiarId}_play", value.playXp)
            .putInt("${value.familiarId}_charms", value.charms)
            .putInt("${value.familiarId}_steps", value.lifetimeSteps)
            .putInt("${value.familiarId}_juggle", value.bestJuggleCombo)
            .apply()
    }
}
