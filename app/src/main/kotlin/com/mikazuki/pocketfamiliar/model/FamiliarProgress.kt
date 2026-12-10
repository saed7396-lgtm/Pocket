package com.mikazuki.pocketfamiliar.model

enum class FamiliarInterest {
    MUSIC, WALKING, FOOD, SLEEP, PLAY, READING, CHARGING, NIGHT
}

enum class TouchInteraction {
    TAP,
    DOUBLE_TAP,
    BOOP,
    PET,
    TICKLE,
    THROW,
    CATCH,
    JUGGLE,
    SOFT_CATCH,
    TRICK_THROW,
    AIR_TIME,
}

data class FamiliarPreferences(
    val favoriteInterests: Set<FamiliarInterest> = emptySet(),
    val favoriteTouch: Set<TouchInteraction> = emptySet(),
    val lessPreferredInterests: Set<FamiliarInterest> = emptySet(),
    val lessPreferredTouch: Set<TouchInteraction> = emptySet(),
)

data class FamiliarProgress(
    val familiarId: String,
    val bondXp: Int = 0,
    val playXp: Int = 0,
    val charms: Int = 0,
    val lifetimeSteps: Int = 0,
    val bestJuggleCombo: Int = 0,
    val giftsGiven: Int = 0,
    val catches: Int = 0,
    val softCatches: Int = 0,
    val trickCatches: Int = 0,
    val boops: Int = 0,
    val bestAirTimeMs: Long = 0L,
    val unlockedAchievements: Set<String> = emptySet(),
) {
    /** Levels are derived from persisted XP, including values earned by older app versions. */
    val level: Int get() = bondLevel
    val bondLevel: Int get() = levelForXp(bondXp)
    val playLevel: Int get() = levelForXp(playXp)

    fun applyReward(reward: FamiliarReward): FamiliarProgress = copy(
        bondXp = (bondXp.toLong() + reward.bondXp.coerceAtLeast(0)).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
        playXp = (playXp.toLong() + reward.playXp.coerceAtLeast(0)).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
        charms = (charms.toLong() + reward.charms.coerceAtLeast(0)).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
    )

    /** Concrete discoveries replace relationship and XP milestones. */
    val signatureMemories: Int get() = listOf(
        lifetimeSteps >= 1_000,
        bestJuggleCombo >= 5,
        giftsGiven >= 1 || unlockedAchievements.isNotEmpty(),
    ).count { it }

    val ascendedSpiritUnlocked: Boolean get() = signatureMemories >= 3
    val nextMemoryHint: String get() = when {
        lifetimeSteps < 1_000 -> "Walk 1,000 steps together"
        bestJuggleCombo < 5 -> "Reach a five-catch combo"
        giftsGiven < 1 && unlockedAchievements.isEmpty() -> "Share a gift or earn an achievement"
        else -> "All signature discoveries found"
    }

    companion object {
        fun levelForXp(xp: Int): Int {
            var level = 1
            var remaining = xp.coerceAtLeast(0)
            var cost = 100
            while (remaining >= cost && level < 50) {
                remaining -= cost
                level++
                cost = 100 + (level - 1) * 35
            }
            return level
        }
    }
}

data class FamiliarReward(
    val bondXp: Int = 0,
    val playXp: Int = 0,
    val charms: Int = 0,
    val preferenceBonusApplied: Boolean = false,
)
