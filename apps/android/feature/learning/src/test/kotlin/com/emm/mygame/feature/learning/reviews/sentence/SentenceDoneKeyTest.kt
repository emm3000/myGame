package com.emm.mygame.feature.learning.reviews.sentence

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.feature.learning.reviews.ReviewIntent
import com.emm.mygame.feature.learning.reviews.ReviewScreen
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import com.emm.mygame.feature.learning.reviews.nowhere
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w411dp-h891dp")
class SentenceDoneKeyTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<ReviewIntent> = mutableListOf()

    private val keyboard = HiddenKeyboardCounter()

    private val sentenceField: SemanticsMatcher = hasContentDescription("La frase entera en inglés")

    @Test
    fun `sends the sentence with the keyboard's done`() {
        draw(writing(TYPED_SENTENCE))

        pressDone()

        assertEquals(listOf<ReviewIntent>(ReviewIntent.CheckTapped), intents)
    }

    @Test
    fun `lets go of the sentence field once the done key sends`() {
        val shown: MutableState<ReviewUiState.Reviewing> = draw(writing(TYPED_SENTENCE))

        pressDone()
        composeRule.runOnIdle { shown.value = shown.value.copy(step = ReviewUiState.ReviewStep.Unreachable) }

        composeRule.onNode(sentenceField).assertIsNotFocused()
    }

    @Test
    fun `sends no blank sentence with the done key`() {
        draw(writing("  "))

        pressDone()

        assertEquals(emptyList<ReviewIntent>(), intents)
    }

    @Test
    fun `sends nothing with the done key while the sentence is being checked`() {
        draw(writing(TYPED_SENTENCE, step = ReviewUiState.ReviewStep.Checking))

        pressDone()

        assertEquals(emptyList<ReviewIntent>(), intents)
    }

    @Test
    fun `sends nothing with the done key while a hint is on its way`() {
        draw(writing(TYPED_SENTENCE, step = ReviewUiState.ReviewStep.Hinting))

        pressDone()

        assertEquals(emptyList<ReviewIntent>(), intents)
    }

    @Test
    fun `closes the keyboard over the blocked Check when the done key finds a blank sentence`() {
        draw(writing(""))

        pressDone()

        composeRule.runOnIdle { assertEquals("times the keyboard was hidden", 1, keyboard.hiddenCount) }
    }

    private fun writing(
        typed: String,
        step: ReviewUiState.ReviewStep = ReviewUiState.ReviewStep.Answering,
    ): ReviewUiState.Reviewing =
        recallingSentence(stage = ReviewUiState.SentenceStage.Writing, typed = typed, step = step)

    private fun pressDone() {
        composeRule.onNode(sentenceField).performScrollTo().performClick()
        composeRule.onNode(sentenceField).performImeAction()
    }

    private fun draw(reviewing: ReviewUiState.Reviewing): MutableState<ReviewUiState.Reviewing> {
        val shown: MutableState<ReviewUiState.Reviewing> = mutableStateOf(reviewing)
        composeRule.setContent {
            MyGameTheme {
                CompositionLocalProvider(LocalSoftwareKeyboardController provides keyboard) {
                    ReviewScreen(
                        state = shown.value,
                        onIntent = { intent: ReviewIntent -> intents += intent },
                        navigation = nowhere,
                    )
                }
            }
        }
        return shown
    }
}

private class HiddenKeyboardCounter : SoftwareKeyboardController {

    var hiddenCount: Int = 0
        private set

    override fun show() = Unit

    override fun hide() {
        hiddenCount += 1
    }
}
