package com.emm.mygame.navigation

import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.LessonStartResult
import com.emm.mygame.core.model.town.TownReadResult
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LearnNavigationTest : AppNavigationFixture() {

    @Test
    fun `a start on Learn opens that lesson's words`() {
        val toStudy: LearnerSnapshot = playedLearner(nextStep = LearnerNextStep.LessonToStudy(firstLesson, text = null))
        signedInReading(TownReadResult.Read(playedTown()), learnerRead = toStudy)
        repeat(2) { learning.answerRead(noReviews) }
        learner.answerStart(LessonStartResult.Started(toStudy))
        tab(LEARN_TAB).performClick()

        waitedFor(
            hasText(STUDY_LESSON_ONE, substring = true) and hasClickAction() and hasAnyAncestor(hasScrollAction()),
        )
            .performScrollTo()
            .performClick()

        waitForLine("I drink water.")
        assertEquals(listOf(firstLesson), learner.lessonStarts)
    }

    private companion object {
        const val LEARN_TAB: String = "Aprender"
        const val STUDY_LESSON_ONE: String = "Estudiar la lección 1"
    }
}
