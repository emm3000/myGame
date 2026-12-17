package com.emm.mygame.navigation

import androidx.compose.ui.test.assertIsDisplayed
import com.emm.mygame.Destination
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner

@RunWith(ParameterizedRobolectricTestRunner::class)
class PageRingNavigationTest(private val page: Page) : AppNavigationFixture() {

    enum class Page(val stack: List<Destination>) {
        Today(listOf(Destination.Today)),
        Learn(listOf(Destination.Today, Destination.Lessons)),
        Me(listOf(Destination.Today, Destination.Settings)),
    }

    @Test
    fun `each tab's root draws the ring and reads the learner for it`() {
        showingStack(*page.stack.toTypedArray(), learnerRead = playedLearner(retainedWords = threeOfFive))

        waitForRing(THREE_OF_FIVE)

        ring(THREE_OF_FIVE).assertIsDisplayed()
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun pages(): List<Page> = Page.entries
    }
}
