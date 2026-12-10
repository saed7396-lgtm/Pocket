package com.mikazuki.pocketfamiliar.model

import org.junit.Assert.assertEquals
import org.junit.Test

class FamiliarProgressionTest {
    @Test
    fun levelsAreDerivedFromPersistedXp() {
        assertEquals(1, FamiliarProgress.levelForXp(0))
        assertEquals(1, FamiliarProgress.levelForXp(99))
        assertEquals(2, FamiliarProgress.levelForXp(100))
        assertEquals(2, FamiliarProgress.levelForXp(234))
        assertEquals(3, FamiliarProgress.levelForXp(235))
    }

    @Test
    fun rewardsAdvanceBondPlayAndCharmsWithoutOverflow() {
        val current = FamiliarProgress(
            familiarId = "pet",
            bondXp = 90,
            playXp = 225,
            charms = 4,
        )

        val next = current.applyReward(FamiliarReward(bondXp = 15, playXp = 20, charms = 2))

        assertEquals(105, next.bondXp)
        assertEquals(245, next.playXp)
        assertEquals(6, next.charms)
        assertEquals(2, next.bondLevel)
        assertEquals(3, next.playLevel)
        assertEquals(2, next.level)
    }

    @Test
    fun negativeRewardsAreIgnoredAndLargeValuesSaturate() {
        val negative = FamiliarProgress("pet", bondXp = 10, playXp = 20, charms = 3)
            .applyReward(FamiliarReward(bondXp = -5, playXp = -5, charms = -1))
        assertEquals(10, negative.bondXp)
        assertEquals(20, negative.playXp)
        assertEquals(3, negative.charms)

        val saturated = FamiliarProgress("pet", bondXp = Int.MAX_VALUE, playXp = Int.MAX_VALUE, charms = Int.MAX_VALUE)
            .applyReward(FamiliarReward(bondXp = 1, playXp = 1, charms = 1))
        assertEquals(Int.MAX_VALUE, saturated.bondXp)
        assertEquals(Int.MAX_VALUE, saturated.playXp)
        assertEquals(Int.MAX_VALUE, saturated.charms)
    }
}
