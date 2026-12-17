package com.emm.mygame.feature.lessons.text

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.texts.TextRepository
import com.emm.mygame.core.model.learning.texts.TextResult
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.model.voice.PhoneVoice
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.FakeTextRepository
import com.emm.mygame.feature.lessons.lessonsBindings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.core.KoinApplication
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.time.Clock

@RunWith(RobolectricTestRunner::class)
class LessonsTextRouteTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val texts: FakeTextRepository = FakeTextRepository()

    private val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)

    private var isOnScreen: Boolean by mutableStateOf(true)

    private var settingsOpens: Int = 0

    private val graph: KoinApplication = koinApplication {
        allowOverride(false)
        modules(
            lessonsBindings,
            module {
                single<TextRepository> { texts }
                single<Clock> { Clock.System }
                single<PhoneVoice> { FakePhoneVoice(canSpeak = true) }
                single<PhoneRecorder> { recorder }
            },
        )
    }

    @Test
    fun `draws the text the route was opened on`() {
        texts.answerText(TextResult.Read(courseText))

        showRoute(courseTextId)

        composeRule.waitUntil { isTitleShown() }
    }

    @Test
    fun `opens the text its destination gives`() {
        val destinationText: TextId = TextId("text-7")
        texts.answerText(TextResult.Read(courseText.copy(id = destinationText)))

        showRoute(destinationText)
        composeRule.waitUntil { texts.reads.isNotEmpty() }

        assertEquals(listOf(destinationText), texts.reads)
    }

    @Test
    fun `leaving the text keeps the running take`() {
        recordingTheRiver()
        assertTrue("the microphone is closed", recorder.isRecording)

        isOnScreen = false
        composeRule.waitForIdle()

        assertEquals(false to setOf(RIVER_SENTENCE), recorder.isRecording to recorder.heldFrames)
    }

    @Test
    fun `a microphone the phone's dialog grants starts the take`() {
        recorder.allow(isAllowed = false)

        recordingTheRiver(answer = true)

        assertTrue("the microphone is closed", recorder.isRecording)
    }

    @Test
    fun `the settings link of a refused microphone opens the phone's settings`() {
        recorder.allow(isAllowed = false)
        recordingTheRiver(answer = false)

        composeRule.onNodeWithText("Abrir los ajustes").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(1, settingsOpens)
    }

    private fun recordingTheRiver(answer: Boolean = true) {
        texts.answerText(TextResult.Read(courseText))
        showRoute(courseTextId, answer)
        composeRule.waitUntil { isTitleShown() }
        composeRule.onAllNodesWithText("Dilo")[0].performScrollTo().performClick()
        composeRule.onNodeWithText("Grabar").performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    private fun isTitleShown(): Boolean =
        composeRule.onAllNodes(isHeading() and hasText("A New Course")).fetchSemanticsNodes().isNotEmpty()

    private fun showRoute(text: TextId, answer: Boolean = true) {
        composeRule.setContent {
            KoinIsolatedContext(context = graph) {
                MyGameTheme {
                    if (isOnScreen) {
                        LessonsTextRoute(
                            text = text,
                            navigation = LessonsTextNavigation(
                                onLessonsOpen = {},
                                onRecordSettingsOpen = { settingsOpens += 1 },
                            ),
                            rememberRecordAsk = { onAnswer: (Boolean) -> Unit -> { onAnswer(answer) } },
                        )
                    }
                }
            }
        }
    }
}
