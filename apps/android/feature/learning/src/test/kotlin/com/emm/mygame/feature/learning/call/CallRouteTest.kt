package com.emm.mygame.feature.learning.call

import android.os.Bundle
import android.os.Parcel
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.platform.app.InstrumentationRegistry
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.call.AnsweredCall
import com.emm.mygame.core.model.learning.call.CallAnswerResult
import com.emm.mygame.core.model.learning.call.CallExchange
import com.emm.mygame.core.model.learning.call.CallId
import com.emm.mygame.core.model.learning.call.CallOfferResult
import com.emm.mygame.core.model.learning.call.CallReply
import com.emm.mygame.core.model.learning.call.CallReplyResult
import com.emm.mygame.core.testing.FakeCallRepository
import com.emm.mygame.core.testing.FakeFinishedCalls
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.FakeRealCall
import com.emm.mygame.core.testing.threeCallPhrases
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowLog
import java.io.File
import kotlin.time.Clock

@RunWith(RobolectricTestRunner::class)
class CallRouteTest {

    @get:Rule
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    private val calls: FakeCallRepository = FakeCallRepository()

    private val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)

    private var closeCount: Int = 0

    private val field: SemanticsMatcher = hasSetTextAction()

    @Test
    fun `the system's back ends the call at once and stops the voice`() {
        answerCall()

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        assertEquals(1 to false, closeCount to voice.isSpeaking)
    }

    @Test
    fun `Hang up ends the call at once and stops the voice`() {
        answerCall()

        tap("Colgar")

        assertEquals(1 to false, closeCount to voice.isSpeaking)
    }

    @Test
    fun `nothing of the conversation is in a file, in the saved state or in a log`() {
        haveAnExchange()

        assertEquals(
            listOf(emptyList<String>(), emptyList(), emptyList()),
            listOf(savedState(), filesHeld(), logsHeld()).map(::spokenTextsIn),
        )
    }

    @Test
    fun `nothing that holds the conversation prints it, so no crash message can`() {
        val exchange = CallExchange(reply = SENT, line = LINE)
        val holders: List<Any> = listOf(
            exchange,
            AnsweredCall(CallId("call-1"), threeCallPhrases(), firstLine = LINE),
            CallReply(turn = 2, text = WRITTEN, exchanges = listOf(exchange)),
            CallReplyResult.LineArrived(line = LINE, saidWords = emptyList(), isLast = false),
            CallUiState.Ongoing(
                phrases = threeCallPhrases(),
                saidWords = emptySet(),
                line = LINE,
                isLineUnheard = false,
                reply = WRITTEN,
                step = CallUiState.Step.Replying,
            ),
            CallIntent.ReplyChanged(WRITTEN),
        )

        assertEquals(emptyList<String>(), spokenTextsIn(holders.joinToString()))
    }

    @Test
    fun `the system's back while Answer is on its way starts no call`() {
        openCall()

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        answerArrives()
        composeRule.waitForIdle()

        assertEquals(1 to emptyList<List<String>>(), closeCount to voice.said)
    }

    private fun answerArrives() {
        calls.answerCall(
            CallAnswerResult.Answered(AnsweredCall(CallId("call-1"), threeCallPhrases(), firstLine = "Finally!")),
        )
    }

    private fun answerCall() {
        answerArrives()
        openCall()
    }

    private fun openCall() {
        calls.answerOffer(CallOfferResult.Offered(threeCallPhrases()))
        val viewModel = CallViewModel(calls, FakeFinishedCalls(), voice, FakeRealCall(), Clock.System)
        composeRule.setContent {
            MyGameTheme { CallRoute(serverNow = { null }, onClose = { closeCount += 1 }, viewModel = viewModel) }
        }
        tap("Contestar")
    }

    private fun haveAnExchange() {
        answerCall()
        calls.answerReply(CallReplyResult.LineArrived(LINE, saidWords = emptyList(), isLast = false))
        tap("Parar")
        composeRule.onNode(field).performScrollTo().performTextInput(SENT)
        tap("Enviar")
        composeRule.onNode(hasText(LINE)).assertExists()
        tap("Parar")
        composeRule.onNode(field).performScrollTo().performTextInput(WRITTEN)
        composeRule.waitForIdle()
    }

    private fun tap(label: String) {
        composeRule.onNode(hasText(label) and hasClickAction()).performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    private fun savedState(): String = composeRule.runOnUiThread {
        val saved = Bundle()
        InstrumentationRegistry.getInstrumentation().callActivityOnSaveInstanceState(composeRule.activity, saved)
        val parcel: Parcel = Parcel.obtain()
        parcel.writeBundle(saved)
        textOf(parcel.marshall()).also { parcel.recycle() }
    }

    private fun filesHeld(): String = composeRule.activity.dataDir.walkTopDown()
        .filter(File::isFile)
        .joinToString { file: File -> textOf(file.readBytes()) }

    private fun logsHeld(): String = ShadowLog.getLogs().joinToString { entry -> "${entry.msg} ${entry.throwable}" }

    private fun textOf(bytes: ByteArray): String = bytes.filter { byte: Byte -> byte != 0.toByte() }
        .toByteArray().toString(Charsets.UTF_8)

    private fun spokenTextsIn(held: String): List<String> =
        listOf(SENT, LINE, WRITTEN).filter { spoken: String -> spoken in held }

    private companion object {
        const val SENT: String = "My zebra ate the slides."
        const val LINE: String = "Which walrus has the backup?"
        const val WRITTEN: String = "The otter upstairs."
    }
}
