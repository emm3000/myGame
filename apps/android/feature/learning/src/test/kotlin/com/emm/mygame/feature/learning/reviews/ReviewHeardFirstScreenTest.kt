package com.emm.mygame.feature.learning.reviews

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.control.MyGameRegistering
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.placement.ChoiceId
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ReviewHeardFirstScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<ReviewIntent> = mutableListOf()

    private val shownSchool: ReviewUiState.ReviewCard.Recognition =
        dealtSchool.card as ReviewUiState.ReviewCard.Recognition

    private val heardSchool: ReviewUiState.ReviewCard.Recognition = shownSchool.copy(isShown = false)

    private val heardFirst: ReviewUiState.Reviewing = dealtSchool.copy(card = heardSchool, isDealtFromStack = false)

    private val isButton: SemanticsMatcher = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

    private fun draw(state: ReviewUiState): MutableState<ReviewUiState> {
        val drawn: MutableState<ReviewUiState> = mutableStateOf(state)
        composeRule.setContent {
            MyGameTheme {
                ReviewScreen(
                    state = drawn.value,
                    onIntent = { intent: ReviewIntent -> intents += intent },
                    onDone = {},
                )
            }
        }
        return drawn
    }

    private fun tap(text: String) {
        composeRule.onNodeWithText(text).performScrollTo().performClick()
    }

    private fun assertWordAndFrameDrawn() {
        composeRule.onNodeWithText("school").assertExists()
        composeRule.onNodeWithText("The kids walk to school.").assertExists()
    }

    @Test
    fun `a recognition heard first draws neither its word nor its frame`() {
        draw(heardFirst)

        composeRule.onNodeWithText("school", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a recognition heard first asks what the heard word means`() {
        draw(heardFirst)

        composeRule.onNodeWithText("Escucha. ¿Qué significa la palabra?").assertExists()
        composeRule.onNodeWithText("¿Qué significa?").assertDoesNotExist()
    }

    @Test
    fun `a choice is tapped with the word and the frame out of sight`() {
        draw(heardFirst)

        composeRule.onNodeWithText("school", substring = true).assertDoesNotExist()
        tap("escuela")

        assertEquals(listOf<ReviewIntent>(ReviewIntent.ChoiceChosen(ChoiceId("4e5f6a7b"))), intents)
    }

    @Test
    fun `Listen is a named button that asks for the voice`() {
        draw(heardFirst)

        composeRule.onNode(hasText("Escuchar") and isButton).performScrollTo().performClick()

        assertEquals(listOf<ReviewIntent>(ReviewIntent.ListenTapped), intents)
    }

    @Test
    fun `Show is a named button that asks for the sentence`() {
        draw(heardFirst)

        composeRule.onNode(hasText("Mostrar la frase") and isButton).performScrollTo().performClick()

        assertEquals(listOf<ReviewIntent>(ReviewIntent.ShowTapped), intents)
    }

    @Test
    fun `Listen reads Stop while the voice sounds`() {
        draw(heardFirst.copy(card = heardSchool.copy(listen = quietListen.copy(isSounding = true))))

        composeRule.onNodeWithText("Escuchar").assertDoesNotExist()
        tap("Detener")

        assertEquals(listOf<ReviewIntent>(ReviewIntent.ListenTapped), intents)
    }

    @Test
    fun `a shown recognition keeps Listen beside its word and its frame`() {
        draw(heardFirst.copy(card = shownSchool))

        assertWordAndFrameDrawn()
        composeRule.onNodeWithText("Escuchar").assertExists()
        composeRule.onNodeWithText("Mostrar la frase").assertDoesNotExist()
    }

    @Test
    fun `a rated recognition draws its word and its frame though Show was never tapped`() {
        draw(heardFirst.copy(step = ReviewUiState.ReviewStep.Correct(retainedLesson = null)))

        assertWordAndFrameDrawn()
        composeRule.onNodeWithText("Mostrar la frase").assertDoesNotExist()
    }

    @Test
    fun `a phone with no voice blocks Listen with its reason`() {
        draw(heardFirst.copy(card = shownSchool.copy(listen = quietListen.copy(canListen = false))))

        composeRule.onNode(hasText("Escuchar") and hasStateDescription(NO_VOICE)).assertExists()
        assertWordAndFrameDrawn()
    }

    @Test
    fun `a recall draws no Listen`() {
        draw(heardFirst.copy(card = reviewCardOf(homeRecall, quietListen)))

        composeRule.onNodeWithText("Escuchar").assertDoesNotExist()
        composeRule.onNodeWithText("Mostrar la frase").assertDoesNotExist()
    }

    @Test
    fun `Show deals no card a second time`() {
        val drawn: MutableState<ReviewUiState> = draw(dealtSchool.copy(card = heardSchool))
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false

        composeRule.runOnIdle { drawn.value = dealtSchool }
        repeat(FRAMES_TO_REDRAW) {
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.waitForIdle()
        }

        assertWordAndFrameDrawn()
        assertEquals(emptyList<MyGameRegistering>(), registeringNodesOf(composeRule).filter { it.fraction < 1f })
    }

    private companion object {
        const val FRAMES_TO_REDRAW: Int = 3

        const val NO_VOICE: String =
            "Townword no puede usar una voz de inglés de Estados Unidos en tu teléfono ahora mismo."
    }
}
