package com.mikazuki.pocketfamiliar.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FamiliarRewardEngineTest {

    @Test
    fun favoriteInterestAddsBonusWithoutReducingBaseReward() {
        val preferences = FamiliarPreferences(
            favoriteInterests = setOf(FamiliarInterest.WALKING),
            lessPreferredInterests = setOf(FamiliarInterest.MUSIC),
        )

        val favorite = FamiliarRewardEngine.rewardForInterest(
            baseBondXp = 10,
            baseCharms = 2,
            interest = FamiliarInterest.WALKING,
            preferences = preferences,
        )
        val ordinary = FamiliarRewardEngine.rewardForInterest(
            baseBondXp = 10,
            baseCharms = 2,
            interest = FamiliarInterest.MUSIC,
            preferences = preferences,
        )

        assertEquals(12, favorite.bondXp)
        assertEquals(2, favorite.charms)
        assertTrue(favorite.preferenceBonusApplied)
        assertEquals(10, ordinary.bondXp)
        assertEquals(2, ordinary.charms)
        assertFalse(ordinary.preferenceBonusApplied)
    }

    @Test
    fun stepRewardsAreGrantedInTwoHundredFiftyStepChunks() {
        val preferences = FamiliarPreferences(
            favoriteInterests = setOf(FamiliarInterest.WALKING),
        )

        assertEquals(0, FamiliarRewardEngine.rewardForSteps(249, preferences).bondXp)
        assertEquals(1, FamiliarRewardEngine.rewardForSteps(250, preferences).bondXp)
        assertEquals(2, FamiliarRewardEngine.rewardForSteps(500, preferences).bondXp)
        assertEquals(0, FamiliarRewardEngine.rewardForSteps(-500, preferences).bondXp)
    }

    @Test
    fun favoriteTouchBonusNeverLowersTheBasePlayReward() {
        val ordinary = FamiliarRewardEngine.rewardForInteraction(
            TouchInteraction.JUGGLE,
            FamiliarPreferences(),
            combo = 3,
        )
        val favorite = FamiliarRewardEngine.rewardForInteraction(
            TouchInteraction.JUGGLE,
            FamiliarPreferences(favoriteTouch = setOf(TouchInteraction.JUGGLE)),
            combo = 3,
        )

        assertEquals(7, ordinary.playXp)
        assertEquals(8, favorite.playXp)
        assertTrue(favorite.preferenceBonusApplied)
    }
}
