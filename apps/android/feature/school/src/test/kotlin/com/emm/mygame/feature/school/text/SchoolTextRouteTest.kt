package com.emm.mygame.feature.school.text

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
import com.emm.mygame.core.model.town.TownTextRepository
import com.emm.mygame.core.model.town.TownTextResult
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.model.voice.PhoneVoice
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.FakeTownTextRepository
import com.emm.mygame.feature.school.schoolBindings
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
class SchoolTextRouteTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val texts: FakeTownTextRepository = FakeTownTextRepository()

    private val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)

    private var isOnScreen: Boolean by mutableStateOf(true)

    private var noTownCount: Int = 0

    private var settingsOpens: Int = 0

    private val graph: KoinApplication = koinApplication {
        allowOverride(false)
        modules(
            schoolBindings,
            module {
                single<TownTextRepository> { texts }
                single<Clock> { Clock.System }
                single<PhoneVoice> { FakePhoneVoice(canSpeak = true) }
                single<PhoneRecorder> { recorder }
            },
        )
    }

    @Test
    fun `draws the text the route was opened on`() {
        texts.answerText(TownTextResult.Read(courseText))

        showRoute(courseTextId)

        composeRule.waitUntil { isTitleShown() }
    }

    @Test
    fun `opens the text its destination gives`() {
        val destinationText: TextId = TextId("text-7")
        texts.answerText(TownTextResult.Read(courseText.copy(id = destinationText)))

        showRoute(destinationText)
        composeRule.waitUntil { texts.reads.isNotEmpty() }

        assertEquals(listOf(destinationText), texts.reads)
    }

    @Test
    fun `leaves for the town when the player holds none`() {
        texts.answerText(TownTextResult.NoTown)

        showRoute(courseTextId)
        composeRule.waitForIdle()

        assertEquals(1, noTownCount)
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
        texts.answerText(TownTextResult.Read(courseText))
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
                        SchoolTextRoute(
                            text = text,
                            navigation = SchoolTextNavigation(
                                onNoTown = { noTownCount += 1 },
                                onSchoolOpen = {},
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
