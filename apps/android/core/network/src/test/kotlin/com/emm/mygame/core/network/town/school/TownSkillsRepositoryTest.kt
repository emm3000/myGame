package com.emm.mygame.core.network.town.school

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.town.TownReadResult
import com.emm.mygame.core.model.town.TownResourceKind
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.network.town.TownRepositoryFixture
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class TownSkillsRepositoryTest : TownRepositoryFixture() {

    @Test
    fun `reads each earned skill with its resource and percent`() = runTest {
        api.enqueue(json(200, townEarning(SKILL)))

        val read: TownSnapshot = (town().read() as TownReadResult.Read).town

        assertEquals(
            listOf(TownSnapshot.EarnedSkill(LessonId("lesson-1"), TownResourceKind.Food, ratePercent = 5)),
            read.skills,
        )
    }

    @Test
    fun `answers unreachable for a skill on a resource the client does not know`() = runTest {
        api.enqueue(json(200, townEarning(SKILL.replace("food", "oil"))))

        assertEquals(TownReadResult.Unreachable, town().read())
    }

    private fun townEarning(skill: String): String = TOWN.replace(""""skills":[]""", """"skills":[$skill]""")

    private companion object {
        const val SKILL: String =
            """{"lessonId":"lesson-1","resource":"food","ratePercent":5,"earnedAt":"2026-11-04T10:00:00.000Z"}"""
    }
}
