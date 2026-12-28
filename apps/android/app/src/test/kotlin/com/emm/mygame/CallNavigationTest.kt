package com.emm.mygame

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.model.learning.call.CallOfferResult
import com.emm.mygame.core.testing.threeCallPhrases
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CallNavigationTest : SignedInScreenFixture() {

    private val onReview: List<Destination> = listOf(Destination.Home, Destination.ReviewTab)

    private fun openCallPage() {
        calls.answerOffer(CallOfferResult.Offered(threeCallPhrases()))
        showing(Destination.Home, Destination.ReviewTab, Destination.Call)
        waitFor(hasText("Dana te está llamando"))
    }

    @Test
    fun `opening the page before a call sends the offer alone`() {
        openCallPage()

        assertEquals(1 to 0, calls.offerReadCount to calls.answerCount)
        assertEquals(listOf(0, 0, 0), listOf(learning.readCount, lessonReadings.reads.size, learner.lessonStarts.size))
    }

    @Test
    fun `the page before a call has no navigation bar`() {
        openCallPage()

        composeRule.onNode(hasText("Inicio") and hasClickAction()).assertDoesNotExist()
    }

    @Test
    fun `the close button returns to Review and stores no call`() {
        openCallPage()

        composeRule.onNode(hasContentDescription("Cerrar")).performClick()
        composeRule.waitForIdle()

        assertEquals(onReview to 0, shownStack?.toList() to calls.answerCount)
    }

    @Test
    fun `Not now returns to Review and stores no call`() {
        openCallPage()

        composeRule.onNode(hasText("Ahora no")).performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(onReview to 0, shownStack?.toList() to calls.answerCount)
    }
}
