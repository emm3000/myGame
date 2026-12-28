package com.emm.mygame

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.emm.mygame.core.model.learning.call.AnsweredCall
import com.emm.mygame.core.model.learning.call.CallAnswerResult
import com.emm.mygame.core.model.learning.call.CallId
import com.emm.mygame.core.model.learning.call.CallOfferResult
import com.emm.mygame.core.model.learning.call.CallRefusal
import com.emm.mygame.core.testing.threeCallPhrases
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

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
    fun `a spent budget names tomorrow by the server's time and not the phone's`() {
        val serverTime: Instant = readAt - 30.days
        showing(Destination.Home, Destination.ReviewTab, Destination.Call)
        composeRule.runOnIdle { learner.hold(learnerOf(serverTime)) }

        calls.answerOffer(CallOfferResult.Refused(CallRefusal.BudgetSpent(nextAt = serverTime + 1.days)))

        waitFor(hasText("La próxima se abre mañana", substring = true))
    }

    @Test
    fun `the system's back ends a call and returns to Review`() {
        calls.answerCall(CallAnswerResult.Answered(AnsweredCall(CallId("call-1"), threeCallPhrases(), "Finally!")))
        openCallPage()
        composeRule.onNode(hasText("Contestar")).performScrollTo().performClick()
        waitFor(hasText("Finally!"))

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        assertEquals(onReview, shownStack?.toList())
    }

    @Test
    fun `Done at the end of a call returns to Review`() {
        calls.answerCall(CallAnswerResult.Answered(AnsweredCall(CallId("call-1"), threeCallPhrases(), "Finally!")))
        openCallPage()
        tap("Contestar")
        waitFor(hasText("Finally!"))
        tap("Parar")
        composeRule.onNode(hasSetTextAction()).performScrollTo().performTextInput("My car broke down.")
        tap("Enviar")
        tap("Colgar")

        waitFor(hasText("Dijiste 0 de 3"))
        tap("Listo")

        assertEquals(onReview, shownStack?.toList())
    }

    private fun tap(label: String) {
        composeRule.onNode(hasText(label) and hasClickAction()).performScrollTo().performClick()
        composeRule.waitForIdle()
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
