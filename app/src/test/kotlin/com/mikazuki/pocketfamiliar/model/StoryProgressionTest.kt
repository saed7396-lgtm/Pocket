package com.mikazuki.pocketfamiliar.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryProgressionTest {

    private fun attendants(
        bond: Int = 10,
        play: Int = 5,
        achievements: Int = 3,
        memories: Int = 3,
    ) = listOf("emi", "kaelani", "mira").map { id ->
        AttendantStoryProgress(
            familiarId = id,
            bondLevel = bond,
            playLevel = play,
            achievementCount = achievements,
            memoryCount = memories,
        )
    }

    @Test
    fun ascendedSpiritRequiresBondFiveAndAchievementForEveryAttendant() {
        assertTrue(BossRestorationState(attendants = attendants(bond = 5, achievements = 1)).canUnlockSeraphiAscendedSpirit)
        assertFalse(BossRestorationState(attendants = attendants(bond = 4, achievements = 1)).canUnlockSeraphiAscendedSpirit)
        assertFalse(BossRestorationState(attendants = attendants(bond = 5, achievements = 0)).canUnlockSeraphiAscendedSpirit)
    }

    @Test
    fun restoredHumanRequiresEveryProgressionThresholdForAllThree() {
        assertTrue(BossRestorationState(attendants = attendants()).canRestoreSeraphiHumanForm)
        assertFalse(BossRestorationState(attendants = attendants(bond = 9)).canRestoreSeraphiHumanForm)
        assertFalse(BossRestorationState(attendants = attendants(play = 4)).canRestoreSeraphiHumanForm)
        assertFalse(BossRestorationState(attendants = attendants(achievements = 2)).canRestoreSeraphiHumanForm)
        assertFalse(BossRestorationState(attendants = attendants(memories = 2)).canRestoreSeraphiHumanForm)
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
