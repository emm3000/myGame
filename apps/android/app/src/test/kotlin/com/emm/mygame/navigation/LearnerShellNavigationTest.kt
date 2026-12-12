package com.emm.mygame.navigation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import com.emm.mygame.Destination
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.town.TownReadResult
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LearnerShellNavigationTest : AppNavigationFixture() {

    private val reviewsDue: LearnerNextStep = LearnerNextStep.Reviews(count = 3, readFirst = emptyList())

    @Test
    fun `the ring shows the learner's retained words for a player with no town`() {
        showingStack(
            Destination.Today,
            Destination.Settings,
            townRead = TownReadResult.NoTown,
            learnerRead = playedLearner(retainedWords = threeOfFive),
        )

        waitForRing(THREE_OF_FIVE)

        ring(THREE_OF_FIVE).assertIsDisplayed()
    }

    @Test
    fun `the bar counts the learner's reviews due for a player with no town`() {
        showingStack(
            Destination.Today,
            Destination.Settings,
            townRead = TownReadResult.NoTown,
            learnerRead = playedLearner(nextStep = reviewsDue),
        )

        waitedFor(hasContentDescription(REVIEWS_DUE)).assertIsDisplayed()
    }

    @Test
    fun `the bar counts the reviews due over a door opened with no learner held`() {
        showingStack(Destination.Today, Destination.News, learnerRead = playedLearner(nextStep = reviewsDue))

        waitedFor(hasContentDescription(REVIEWS_DUE)).assertIsDisplayed()
    }

    private companion object {
        const val REVIEWS_DUE: String = "Aprender, Repasos pendientes: 3"
    }
}
