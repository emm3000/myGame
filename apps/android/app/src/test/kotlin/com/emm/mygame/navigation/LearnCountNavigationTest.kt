package com.emm.mygame.navigation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import com.emm.mygame.Destination
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.town.building.TownBuildingKind
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

@RunWith(RobolectricTestRunner::class)
class LearnCountNavigationTest : AppNavigationFixture() {

    @Test
    fun `a review falling due while the town is open raises the bar's count`() {
        assertOneReadRaisesTheCountOver(Destination.Today, Destination.Town)
    }

    @Test
    fun `a review falling due while a place is open raises the bar's count`() {
        assertOneReadRaisesTheCountOver(
            Destination.Today,
            Destination.Town,
            Destination.Place(TownBuildingKind.Homes),
        )
    }

    @Test
    fun `a review falling due while Me is open raises the bar's count`() {
        assertOneReadRaisesTheCountOver(Destination.Today, Destination.Settings)
    }

    @Test
    fun `a review falling due while a door is open raises the bar's count`() {
        assertOneReadRaisesTheCountOver(Destination.Today, Destination.SchoolText(TextId("text-1")))
    }

    @Test
    fun `a review falling due while Today is open raises the bar's count`() {
        assertOneReadRaisesTheCountOver(Destination.Today)
    }

    @Test
    fun `a review falling due while Learn is open raises the bar's count`() {
        assertOneReadRaisesTheCountOver(Destination.Today, Destination.School)
    }

    private fun assertOneReadRaisesTheCountOver(vararg opened: Destination) {
        learner.answerRead(LearnerReadResult.Read(playedLearner().copy(nextDueAt = readAt + untilDue)))
        showingStack(*opened, learnerRead = reviewsDue)
        composeRule.waitForIdle()
        composeRule.onNode(hasContentDescription(REVIEWS_DUE)).assertDoesNotExist()
        assertEquals(1, learner.readCount)

        pass(untilDue + 1.seconds)

        waitedFor(hasContentDescription(REVIEWS_DUE)).assertIsDisplayed()
        assertEquals(2, learner.readCount)
    }

    private fun pass(time: Duration) {
        clock.pass(time)
        ShadowLooper.idleMainLooper(time.inWholeSeconds, TimeUnit.SECONDS)
        composeRule.waitForIdle()
    }

    private companion object {
        val untilDue: Duration = 30.seconds
        const val REVIEWS_DUE: String = "Aprender, Repasos pendientes: 3"
    }
}
