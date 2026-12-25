package com.emm.mygame.navigation

import androidx.compose.ui.test.assertIsDisplayed
import com.emm.mygame.Destination
import com.emm.mygame.barTab
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

@RunWith(RobolectricTestRunner::class)
class ReviewCountNavigationTest : AppNavigationFixture() {

    @Test
    fun `a review falling due while Me is open raises the bar's count`() {
        assertOneReadRaisesTheCountOver(Destination.Home, Destination.Me)
    }

    @Test
    fun `a review falling due while Settings is open raises the bar's count`() {
        assertOneReadRaisesTheCountOver(Destination.Home, Destination.Me, Destination.Settings)
    }

    @Test
    fun `a review falling due while a door is open raises the bar's count`() {
        assertOneReadRaisesTheCountOver(Destination.Home, Destination.LessonsText(TextId("text-1")))
    }

    @Test
    fun `a review falling due while Home is open raises the bar's count`() {
        assertOneReadRaisesTheCountOver(Destination.Home)
    }

    @Test
    fun `a review falling due while Review is open raises the bar's count`() {
        assertOneReadRaisesTheCountOver(Destination.Home, Destination.ReviewTab)
    }

    private fun assertOneReadRaisesTheCountOver(vararg opened: Destination) {
        learner.answerRead(LearnerReadResult.Read(playedLearner().copy(nextDueAt = readAt + untilDue)))
        showingStack(*opened, learnerRead = reviewsDue)
        composeRule.waitForIdle()
        composeRule.onNode(barTab("Repaso")).assertExists()
        composeRule.onNode(barTab(REVIEWS_DUE)).assertDoesNotExist()
        assertEquals(1, learner.readCount)

        pass(untilDue + 1.seconds)

        waitedFor(barTab(REVIEWS_DUE)).assertIsDisplayed()
        assertEquals(2, learner.readCount)
    }

    private fun pass(time: Duration) {
        clock.pass(time)
        ShadowLooper.idleMainLooper(time.inWholeSeconds, TimeUnit.SECONDS)
        composeRule.waitForIdle()
    }

    private companion object {
        val untilDue: Duration = 30.seconds
        const val REVIEWS_DUE: String = "Repaso, Repasos pendientes: 3"
    }
}
