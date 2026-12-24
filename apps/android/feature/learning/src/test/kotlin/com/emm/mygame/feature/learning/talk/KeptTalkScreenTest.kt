package com.emm.mygame.feature.learning.talk

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.model.voice.KeptTalk
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import com.emm.mygame.core.ui.voice.VoiceControlsState.Recorder
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.TimeZone
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
class KeptTalkScreenTest {

    @get:Rule
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    private val intents: MutableList<TalkIntent> = mutableListOf()

    private val phoneZone: TimeZone = TimeZone.getDefault()

    private val offering: TalkUiState.Taking = TalkUiState.Taking(
        task = TalkTask.DailyUpdate,
        keptLengths = emptyList(),
        recorder = Recorder.Ready,
        lost = null,
        isAskingToLeave = false,
        isPickingTask = false,
        last = KeptTalk(Instant.parse("2026-12-25T03:00:00Z"), firstLength = 58.seconds, lastLength = 30.seconds),
    )

    private val ended: TalkUiState.Ended = TalkUiState.Ended(
        task = TalkTask.DailyUpdate,
        firstLength = 58.seconds,
        lastLength = 30.seconds,
        asked = null,
        isSounding = false,
        isAskingToDelete = false,
    )

    private var state: TalkUiState by mutableStateOf(offering)

    @Before
    fun setThePhoneToLima() {
        TimeZone.setDefault(TimeZone.getTimeZone("America/Lima"))
    }

    @After
    fun restoreThePhonesZone() {
        TimeZone.setDefault(phoneZone)
    }

    @Test
    fun `the link names the day of the last talk by the phone's calendar, and opens it`() {
        draw(offering)

        composeRule.onNode(hasText("Escuchar la anterior, del 24 dic") and hasClickAction())
            .performScrollTo()
            .performClick()

        assertEquals(listOf<TalkIntent>(TalkIntent.LastTalkTapped), intents)
    }

    @Test
    fun `the link is drawn before take 1 alone, and only with a kept talk`() {
        draw(offering)

        val isDrawn: List<Boolean> = listOf(
            offering,
            offering.copy(last = null),
            offering.copy(recorder = Recorder.Recording(left = 42.seconds)),
            offering.copy(keptLengths = listOf(58.seconds)),
        ).map { drawn: TalkUiState ->
            composeRule.runOnIdle { state = drawn }
            isInTree("Escuchar la anterior, del 24 dic")
        }

        assertEquals(listOf(true, false, false, false), isDrawn)
    }

    @Test
    fun `Delete both asks once in place, with a way to delete and a way to keep`() {
        draw(ended)
        tap("Borrar las dos")
        composeRule.runOnIdle { state = ended.copy(isAskingToDelete = true) }

        composeRule.onNode(hasText("No se pueden recuperar.")).assertExists()
        assertEquals(false, isInTree("Borrar las dos"))
        tap("Conservarlas")
        tap("Borrar")

        assertEquals(listOf(TalkIntent.DeleteTapped, TalkIntent.KeepTapped, TalkIntent.DeleteConfirmed), intents)
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `the question comes into sight as it opens at the largest type`() {
        draw(ended)
        composeRule.onNode(hasText("Borrar las dos")).performScrollTo()

        composeRule.runOnIdle { state = ended.copy(isAskingToDelete = true) }

        assertEquals(
            listOf(true, true, true),
            listOf("No se pueden recuperar.", "Borrar", "Conservarlas")
                .map { line: String -> composeRule.onNode(hasText(line)).isDisplayed() },
        )
    }

    private fun isInTree(line: String): Boolean =
        composeRule.onAllNodes(hasText(line)).fetchSemanticsNodes().isNotEmpty()

    private fun tap(label: String) {
        composeRule.onNode(hasText(label) and hasClickAction()).performScrollTo().performClick()
    }

    private fun draw(opened: TalkUiState) {
        state = opened
        composeRule.setContent {
            MyGameTheme {
                ProvideCopyLanguage(language = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Scaffold)) {
                    TalkScreen(state = state, onIntent = intents::add)
                }
            }
        }
    }
}
