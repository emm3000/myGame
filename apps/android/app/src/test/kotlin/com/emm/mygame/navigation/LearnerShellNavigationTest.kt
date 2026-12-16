package com.emm.mygame.navigation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import com.emm.mygame.Destination
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.town.TownReadResult
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LearnerShellNavigationTest : AppNavigationFixture() {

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
            learnerRead = reviewsDue,
        )

        waitedFor(hasContentDescription(REVIEWS_DUE)).assertIsDisplayed()
    }

    @Test
    fun `the bar counts the reviews due over a door opened with no learner held`() {
        showingStack(Destination.Today, Destination.SchoolText(TextId("text-1")), learnerRead = reviewsDue)

        waitedFor(hasContentDescription(REVIEWS_DUE)).assertIsDisplayed()
    }

    private companion object {
        const val REVIEWS_DUE: String = "Aprender, Repasos pendientes: 3"
    }
}
