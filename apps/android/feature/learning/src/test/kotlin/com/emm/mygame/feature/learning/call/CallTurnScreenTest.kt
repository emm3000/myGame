package com.emm.mygame.feature.learning.call

import android.view.inputmethod.EditorInfo
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.emm.mygame.core.model.learning.call.CallRefusal
import com.emm.mygame.core.testing.threeCallPhrases
import com.emm.mygame.feature.learning.call.CallUiState.Step
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class CallTurnScreenTest : CallScreenFixture() {

    @Test
    fun `while Dana speaks the page holds her line, the phrases, Stop and Hang up`() {
        draw(speaking)

        assertEquals(
            listOf("Finally! What happened?", "find out", "come up", "turn out", "Parar", "Colgar"),
            linesInOrder(),
        )
    }

    @Test
    fun `the learner's turn holds the field, Send, Start over and Hang up`() {
        draw(replying)

        composeRule.onNode(field).assertExists()
        assertEquals(
            listOf("Tu respuesta", "Empezar de nuevo", "Enviar", "Colgar"),
            linesInOrder().takeLast(4),
        )
    }

    @Test
    fun `each control says what the learner did`() {
        draw(speaking)
        tap("Parar")
        composeRule.runOnIdle { drawn = written }
        composeRule.onNode(field).performScrollTo().performTextInput("So, ")
        tap("Enviar")
        tap("Empezar de nuevo")
        tap("Colgar")

        assertEquals(
            listOf(
                CallIntent.StopTapped,
                CallIntent.ReplyChanged("So, My car broke down."),
                CallIntent.SendTapped,
                CallIntent.StartOverTapped,
                CallIntent.HangUpTapped,
            ),
            intents.toList(),
        )
    }

    @Test
    fun `the close button hangs up during a call`() {
        draw(replying)

        composeRule.onNode(hasContentDescription("Cerrar")).performClick()

        assertEquals(listOf<CallIntent>(CallIntent.HangUpTapped) to 0, intents to closeCount)
    }

    @Test
    fun `while Dana thinks the reply stays on the page and neither it nor Send can be used`() {
        draw(written.copy(step = Step.Waiting))

        composeRule.onNode(sendButton).assertIsNotEnabled()
        composeRule.onNode(hasText("Empezar de nuevo")).assertIsNotEnabled()
        composeRule.onNode(hasText("Dana está pensando")).assertExists()
        composeRule.onNode(hasText("My car broke down.")).assertExists()
        composeRule.onNode(hasSetTextAction()).assertDoesNotExist()
    }

    @Test
    fun `Send lets go of the field, so the keyboard leaves the page`() {
        draw(written)
        composeRule.onNode(field).performClick()

        composeRule.onNode(sendButton).performScrollTo().performClick()

        composeRule.onNode(field).assertIsNotFocused()
    }

    @Test
    fun `a goodbye that is read holds no field and no Stop`() {
        draw(speaking.copy(step = Step.Over))

        assertEquals(
            listOf("Finally! What happened?", "find out", "come up", "turn out", "Colgar"),
            linesInOrder(),
        )
    }

    @Test
    fun `a screen reader hears which phrases were said`() {
        draw(replying.copy(saidWords = setOf(threeCallPhrases()[1].word)))

        assertEquals(
            listOf("find out, todavía no", "come up, dicha", "turn out, todavía no"),
            composeRule.onAllNodes(hasContentDescription(", ", substring = true)).fetchSemanticsNodes()
                .flatMap { node -> node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() },
        )
    }

    @Test
    fun `the phone's screen stays on from Answer to the end of the call and only then`() {
        val offered = CallUiState.Offered(threeCallPhrases(), isAnswering = false)
        draw(offered)

        val isKeptOn: List<Boolean?> = listOf(
            offered,
            offered.copy(isAnswering = true),
            speaking,
            replying,
            written.copy(step = Step.Waiting),
            CallUiState.Refused(CallRefusal.TooFewPhrases),
        ).map { state: CallUiState ->
            composeRule.runOnIdle { drawn = state }
            composeRule.runOnIdle { hostView?.keepScreenOn }
        }

        assertEquals(listOf(false, true, true, true, true, false), isKeptOn)
    }

    @Test
    @Config(qualifiers = "+w360dp-h360dp", fontScale = 2.0f)
    fun `Send can be reached at the largest font size above an open keyboard`() {
        draw(written)

        assertTrue("Send is out of sight", composeRule.onNode(sendButton).performScrollTo().isDisplayed())
    }

    @Test
    @Config(qualifiers = "+w360dp-h360dp", fontScale = 2.0f)
    fun `the next line is in sight as it arrives`() {
        draw(written)
        composeRule.onNode(hasText("Colgar")).performScrollTo()

        composeRule.runOnIdle { drawn = speaking.copy(line = "Who has the slides?") }

        assertTrue("the line is out of sight", composeRule.onNode(hasText("Who has the slides?")).isDisplayed())
    }

    @Test
    fun `a screen reader is not told Dana's line while the phone says it`() {
        draw(speaking)

        assertEquals(null, liveRegionOf(speaking.line))
    }

    @Test
    fun `a screen reader is told a line the phone does not say, politely`() {
        draw(replying)

        val regions: List<LiveRegionMode?> = listOf(replying, speaking.copy(step = Step.Over)).map { state ->
            composeRule.runOnIdle { drawn = state }
            liveRegionOf(state.line)
        }

        assertEquals(listOf<LiveRegionMode?>(LiveRegionMode.Polite, LiveRegionMode.Polite), regions)
    }

    @Test
    fun `closing the page while Answer is on its way hangs up`() {
        draw(CallUiState.Offered(threeCallPhrases(), isAnswering = true))

        composeRule.onNode(hasContentDescription("Cerrar")).performClick()
        composeRule.onNode(hasText("Ahora no")).performScrollTo().performClick()

        assertEquals(listOf<CallIntent>(CallIntent.HangUpTapped, CallIntent.HangUpTapped) to 0, intents to closeCount)
    }

    @Test
    fun `a marked phrase stands level with its neighbors`() {
        draw(replying.copy(saidWords = setOf(threeCallPhrases()[0].word)))

        val centers: List<Float> = listOf("find out, dicha", "come up, todavía no").map { spoken ->
            composeRule.onNode(hasContentDescription(spoken)).fetchSemanticsNode().boundsInRoot.center.y
        }

        assertEquals(centers.first(), centers.last(), 1f)
    }

    @Test
    fun `the keyboard is asked not to learn from the reply`() {
        draw(replying)
        composeRule.onNode(field).performClick()

        val request = EditorInfo()
        composeRule.runOnIdle { hostView?.onCreateInputConnection(request) }

        assertEquals(
            EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING,
            request.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING,
        )
    }

    private fun liveRegionOf(line: String): LiveRegionMode? =
        composeRule.onNode(hasText(line)).fetchSemanticsNode().config.getOrNull(SemanticsProperties.LiveRegion)
}
