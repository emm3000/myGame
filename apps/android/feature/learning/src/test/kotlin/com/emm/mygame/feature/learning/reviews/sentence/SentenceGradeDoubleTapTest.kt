package com.emm.mygame.feature.learning.reviews.sentence

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.SentenceGrade
import com.emm.mygame.feature.learning.reviews.PAST_A_DOUBLE_TAP
import com.emm.mygame.feature.learning.reviews.ReviewIntent
import com.emm.mygame.feature.learning.reviews.ReviewScreen
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import com.emm.mygame.feature.learning.reviews.nowhere
import com.emm.mygame.feature.learning.reviews.wayOn
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w891dp-h891dp")
class SentenceGradeDoubleTapTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<ReviewIntent> = mutableListOf()

    private var inputModes: InputModeManager? = null

    private val shown: MutableState<ReviewUiState> = mutableStateOf(
        recallingSentence(stage = ReviewUiState.SentenceStage.Writing, typed = "The town needs workers"),
    )

    @Test
    fun `grades nothing with the second tap of a double tap on check`() {
        val check: Offset = checkTheSentence()

        tapAt(check, afterMillis = INSIDE_A_DOUBLE_TAP)

        assertEquals(listOf<ReviewIntent>(ReviewIntent.CheckTapped), intents)
    }

    @Test
    @Config(fontScale = 2.0f)
    fun `grades nothing with the second tap of a double tap on check at the largest font scale`() {
        val check: Offset = checkTheSentence()

        tapAt(check, afterMillis = INSIDE_A_DOUBLE_TAP)

        assertEquals(listOf<ReviewIntent>(ReviewIntent.CheckTapped), intents)
    }

    @Test
    fun `grades with a tap made once a double tap is over`() {
        val check: Offset = checkTheSentence()

        tapAt(check, afterMillis = PAST_A_DOUBLE_TAP)

        assertEquals(1, intents.filterIsInstance<ReviewIntent.GradeTapped>().size)
    }

    @Test
    fun `grades at once when TalkBack activates a grade`() {
        checkTheSentence()

        composeRule.onNodeWithText(CLOSE_GRADE).performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(ReviewIntent.GradeTapped(SentenceGrade.Close), intents.last())
    }

    @Test
    fun `grades at once when a keyboard activates a grade`() {
        checkTheSentence()

        composeRule.runOnIdle { inputModes?.requestInputMode(InputMode.Keyboard) }
        composeRule.onNodeWithText(CLOSE_GRADE).requestFocus()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithText(CLOSE_GRADE).performKeyInput { pressKey(Key.Enter) }

        assertEquals(ReviewIntent.GradeTapped(SentenceGrade.Close), intents.last())
    }

    private fun checkTheSentence(): Offset {
        composeRule.setContent {
            inputModes = LocalInputModeManager.current
            MyGameTheme {
                Box(modifier = Modifier.size(width = 360.dp, height = 544.dp)) {
                    ReviewScreen(state = shown.value, onIntent = ::answer, navigation = nowhere)
                }
            }
        }
        composeRule.onNode(hasScrollAction()).performTouchInput { swipeUp() }
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
        val check: Offset = composeRule.onNode(wayOn("Comprobar")).fetchSemanticsNode().boundsInRoot.center
        tapAt(check, afterMillis = 0)
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithText(CLOSE_GRADE).assertExists()
        return check
    }

    private fun tapAt(spot: Offset, afterMillis: Long) {
        composeRule.mainClock.advanceTimeBy(afterMillis)
        composeRule.onNode(isRoot()).performTouchInput { click(spot) }
        composeRule.mainClock.advanceTimeByFrame()
    }

    private fun answer(intent: ReviewIntent) {
        intents += intent
        if (intent == ReviewIntent.CheckTapped) shown.value = recallingSentence(stage = longComparedStage)
    }

    private companion object {
        const val CLOSE_GRADE: String = "Tenía la palabra"
        const val INSIDE_A_DOUBLE_TAP: Long = 150
    }
}
