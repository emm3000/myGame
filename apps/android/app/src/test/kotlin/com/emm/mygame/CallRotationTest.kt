package com.emm.mygame

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.model.learning.call.AnsweredCall
import com.emm.mygame.core.model.learning.call.CallAnswerResult
import com.emm.mygame.core.model.learning.call.CallId
import com.emm.mygame.core.model.learning.call.CallOfferResult
import com.emm.mygame.core.testing.FakeCallRepository
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.threeCallPhrases
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.android.controller.ActivityController

@RunWith(RobolectricTestRunner::class)
class CallRotationTest {

    @get:Rule
    val composeRule: ComposeTestRule = createEmptyComposeRule()

    private val calls: FakeCallRepository = FakeCallRepository()

    private val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)

    private val stop: SemanticsMatcher = hasText("Parar") and hasClickAction()

    private val listen: SemanticsMatcher = hasText("Escuchar") and hasClickAction()

    @Before
    fun openACall() {
        calls.answerOffer(CallOfferResult.Offered(threeCallPhrases()))
        calls.answerCall(CallAnswerResult.Answered(AnsweredCall(CallId("call-1"), threeCallPhrases(), LINE)))
        RebuildHostActivity.shown = RebuildHostActivity.Shown(
            app = FakeAppGraph(fakePortBindings(calls = calls, voice = voice)),
            destinations = listOf(Destination.Home, Destination.ReviewTab, Destination.Call),
        )
    }

    @After
    fun forgetTheHostContent() {
        RebuildHostActivity.shown = null
    }

    private fun speaking(): ActivityController<RebuildHostActivity> {
        val host: ActivityController<RebuildHostActivity> =
            Robolectric.buildActivity(RebuildHostActivity::class.java).setup()
        val answer: SemanticsMatcher = hasText("Contestar") and hasClickAction()
        waitFor(answer)
        composeRule.onNode(answer).performScrollTo().performClick()
        waitFor(stop)
        return host
    }

    private fun waitFor(matcher: SemanticsMatcher) {
        composeRule.waitUntil(WAIT_MILLIS) { composeRule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun assertDanaGoesOn() {
        waitFor(stop)
        composeRule.onNode(hasText(LINE)).assertExists()
        assertEquals(true to listOf(listOf(LINE)), voice.isSpeaking to voice.said)
    }

    @Test
    fun `a rotation while Dana speaks changes nothing`() {
        val host: ActivityController<RebuildHostActivity> = speaking()

        RuntimeEnvironment.setQualifiers("+land")
        composeRule.runOnIdle { host.recreate() }

        assertDanaGoesOn()
    }

    @Test
    fun `a theme change while Dana speaks changes nothing`() {
        val host: ActivityController<RebuildHostActivity> = speaking()

        RuntimeEnvironment.setQualifiers("+night")
        composeRule.runOnIdle { host.recreate() }

        assertDanaGoesOn()
    }

    @Test
    fun `a font size change while Dana speaks changes nothing`() {
        val host: ActivityController<RebuildHostActivity> = speaking()

        RuntimeEnvironment.setFontScale(LARGEST_TYPE)
        composeRule.runOnIdle { host.recreate() }

        assertDanaGoesOn()
    }

    @Test
    fun `leaving the app stops Dana, and coming back finds her line with Listen`() {
        val host: ActivityController<RebuildHostActivity> = speaking()

        composeRule.runOnIdle { host.pause().stop() }
        val isSpeakingAway: Boolean = voice.isSpeaking
        composeRule.runOnIdle { host.restart().start().resume() }

        waitFor(listen)
        composeRule.onNode(hasText(LINE)).assertExists()
        assertEquals(false to 1, isSpeakingAway to voice.said.size)
    }

    private companion object {
        const val LINE: String = "Finally! What happened?"
        const val WAIT_MILLIS: Long = 5_000
        const val LARGEST_TYPE: Float = 2f
    }
}
