package com.mikazuki.pocketfamiliar.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryProgressionTest {

    private fun attendants(
        achievements: Int = 3,
        memories: Int = 5,
    ) = listOf("emi", "kaelani", "mira").map { id ->
        AttendantStoryProgress(
            familiarId = id,
            achievementCount = achievements,
            memoryCount = memories,
        )
    }

    @Test
    fun ascendedSpiritRequiresAchievementAndThreeDiscoveriesForEveryAttendant() {
        assertTrue(BossRestorationState(attendants = attendants(achievements = 1, memories = 3)).canUnlockSeraphiAscendedSpirit)
        assertFalse(BossRestorationState(attendants = attendants(achievements = 0, memories = 3)).canUnlockSeraphiAscendedSpirit)
        assertFalse(BossRestorationState(attendants = attendants(achievements = 1, memories = 2)).canUnlockSeraphiAscendedSpirit)
    }

    @Test
    fun restoredHumanRequiresAchievementsAndDiscoveriesForAllThree() {
        assertTrue(BossRestorationState(attendants = attendants()).canRestoreSeraphiHumanForm)
        assertFalse(BossRestorationState(attendants = attendants(achievements = 2)).canRestoreSeraphiHumanForm)
        assertFalse(BossRestorationState(attendants = attendants(memories = 4)).canRestoreSeraphiHumanForm)
    }

    @Test
    fun missingAttendantPreventsEitherRestorationMilestone() {
        val incomplete = attendants().dropLast(1)
        val state = BossRestorationState(attendants = incomplete)
        assertFalse(state.canUnlockSeraphiAscendedSpirit)
        assertFalse(state.canRestoreSeraphiHumanForm)
    }

    @Test
    fun duplicateAttendantCannotReplaceAnotherAttendant() {
        val duplicated = attendants().take(2) + attendants().first()
        val state = BossRestorationState(attendants = duplicated)

        assertFalse(state.canUnlockSeraphiAscendedSpirit)
        assertFalse(state.canRestoreSeraphiHumanForm)
    }
}
