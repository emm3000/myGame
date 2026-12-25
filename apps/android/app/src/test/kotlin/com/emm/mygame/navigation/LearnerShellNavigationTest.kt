package com.emm.mygame.navigation

import androidx.compose.ui.test.assertIsDisplayed
import com.emm.mygame.Destination
import com.emm.mygame.barTab
import com.emm.mygame.core.model.learning.TextId
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LearnerShellNavigationTest : AppNavigationFixture() {

    @Test
    fun `the bar counts the learner's reviews due over Me`() {
        showingStack(Destination.Home, Destination.Me, learnerRead = reviewsDue)

        waitedFor(barTab(REVIEWS_DUE)).assertIsDisplayed()
    }

    @Test
    fun `the bar counts the learner's reviews due over Settings`() {
        showingStack(Destination.Home, Destination.Me, Destination.Settings, learnerRead = reviewsDue)

        waitedFor(barTab(REVIEWS_DUE)).assertIsDisplayed()
    }

    @Test
    fun `the bar counts the reviews due over a door opened with no learner held`() {
        showingStack(Destination.Home, Destination.LessonsText(TextId("text-1")), learnerRead = reviewsDue)

        waitedFor(barTab(REVIEWS_DUE)).assertIsDisplayed()
    }

    private companion object {
        const val REVIEWS_DUE: String = "Repaso, Repasos pendientes: 3"
    }
}
