package com.emm.mygame.feature.learning.talk

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import com.emm.mygame.core.ui.voice.VoiceControlsState.Recorder
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.time.Duration.Companion.seconds

@RunWith(RobolectricTestRunner::class)
class TalkTaskChoiceScreenTest {

    @get:Rule
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    private val intents: MutableList<TalkIntent> = mutableListOf()

    private val ready: TalkUiState.Taking = TalkUiState.Taking(
        task = TalkTask.Help,
        keptLengths = emptyList(),
        recorder = Recorder.Ready,
        lost = null,
        isAskingToLeave = false,
        isPickingTask = false,
        last = null,
    )

    private val picking: TalkUiState.Taking = ready.copy(isPickingTask = true)

    private val titles: List<String> = listOf(
        "Tu daily",
        "Un bug en el que trabajas",
        "Pedir ayuda",
        "Un cambio que hiciste",
        "Háblame de ti",
        "Un problema difícil que resolviste",
    )

    private val link: SemanticsMatcher = hasText("Hablar de otra cosa") and hasClickAction()

    @Test
    fun `the link opens the six tasks in place, in the order of the ADR`() {
        draw(ready)
        assertEquals(emptyList<String>(), rowsInOrder())

        composeRule.onNode(link).performScrollTo().performClick()

        assertEquals(listOf<TalkIntent>(TalkIntent.SomethingElseTapped), intents)
        composeRule.runOnIdle { state = picking }
        assertEquals(titles, rowsInOrder())
        composeRule.onNode(hasText("Yesterday I worked on…")).assertDoesNotExist()
        composeRule.onNode(hasText("¿Qué intentas hacer?")).assertExists()
    }

    @Test
    fun `a screen reader is told which task is open, and that one alone`() {
        draw(picking)

        val open: List<SemanticsNode> = composeRule.onAllNodes(isSelected()).fetchSemanticsNodes()

        assertEquals(listOf("Pedir ayuda"), open.map(::lineOf))
        assertEquals(listOf(Role.RadioButton), open.map { row -> row.config[SemanticsProperties.Role] })
    }

    @Test
    fun `picking one draws its situation, questions and opening line before take 1`() {
        draw(picking)

        composeRule.onNode(hasText("Háblame de ti") and isSelectable()).performScrollTo().performClick()

        assertEquals(listOf<TalkIntent>(TalkIntent.TaskTapped(TalkTask.Yourself)), intents)
        composeRule.runOnIdle { state = ready.copy(task = TalkTask.Yourself) }
        listOf(
            "Es la primera pregunta de una entrevista de trabajo.",
            "¿A qué te dedicas y desde cuándo?",
            "¿Qué trabajo tuyo te da orgullo?",
            "¿Por qué quieres este puesto?",
            "I'm a software developer, and right now I…",
        ).forEach { line: String -> composeRule.onNode(hasText(line)).assertExists() }
    }

    @Test
    fun `a picked task opens at the top of its page`() {
        draw(picking)
        composeRule.onNode(hasText("Háblame de ti") and isSelectable()).performScrollTo()

        composeRule.runOnIdle { state = ready.copy(task = TalkTask.Yourself) }

        assertEquals(true, composeRule.onNode(hasText("Háblame de ti")).isDisplayed())
    }

    @Test
    fun `the open task picked again is shown from the top of its page too`() {
        draw(picking)
        composeRule.onNode(hasText("Pedir ayuda") and isSelectable()).performScrollTo().performClick()

        composeRule.runOnIdle { state = ready }

        assertEquals(true, composeRule.onNode(hasText("Pedir ayuda")).isDisplayed())
    }

    @Test
    fun `the tasks come into sight as they open`() {
        draw(ready)
        composeRule.onNode(link).performScrollTo()

        composeRule.runOnIdle { state = picking }

        assertEquals(true, composeRule.onNode(hasText("Tu daily") and isSelectable()).isDisplayed())
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `Record stays in sight with the tasks open at the largest type`() {
        draw(picking)

        assertEquals(true, composeRule.onNode(hasText("Grabar")).isDisplayed())
        assertEquals(true, composeRule.onNode(hasText("Tu daily") and isSelectable()).isDisplayed())
    }

    @Test
    fun `the link is drawn before take 1 alone`() {
        draw(ready)

        val isDrawn: List<Boolean> = listOf(
            ready,
            ready.copy(lost = TalkUiState.LostTake.Cut),
            picking.copy(recorder = Recorder.Recording(left = 42.seconds)),
            picking.copy(keptLengths = listOf(58.seconds)),
            picking.copy(keptLengths = listOf(58.seconds, 45.seconds)),
        ).map { drawn: TalkUiState ->
            composeRule.runOnIdle { state = drawn }
            composeRule.onAllNodes(link).fetchSemanticsNodes().isNotEmpty() || rowsInOrder().isNotEmpty()
        }

        assertEquals(listOf(true, true, false, false, false), isDrawn)
    }

    private var state: TalkUiState by mutableStateOf(ready)

    private fun rowsInOrder(): List<String> =
        composeRule.onAllNodes(isSelectable()).fetchSemanticsNodes().map(::lineOf)

    private fun lineOf(row: SemanticsNode): String =
        row.config[SemanticsProperties.Text].joinToString { line -> line.text }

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
