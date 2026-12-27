package com.emm.mygame.feature.learning.reviews

import android.text.InputType
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w411dp-h891dp")
class ReviewRecallKeyboardTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `asks the keyboard for no autocorrect on the recall field`() {
        val keyboardRequest: EditorInfo = keyboardRequestOfRecallField()

        assertEquals(0, keyboardRequest.inputType and InputType.TYPE_TEXT_FLAG_AUTO_CORRECT)
    }

    @Test
    fun `asks the keyboard for no capitalization on the recall field`() {
        val capitalizations: Int = InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS or
            InputType.TYPE_TEXT_FLAG_CAP_WORDS or
            InputType.TYPE_TEXT_FLAG_CAP_SENTENCES

        val keyboardRequest: EditorInfo = keyboardRequestOfRecallField()

        assertEquals(0, keyboardRequest.inputType and capitalizations)
    }

    @Test
    fun `asks the keyboard to leave the recall field as typed, with no suggestion to tap`() {
        val leftAsTyped: Int = InputType.TYPE_CLASS_TEXT or
            InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD or
            InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS

        val keyboardRequest: EditorInfo = keyboardRequestOfRecallField()

        assertEquals(leftAsTyped, keyboardRequest.inputType)
    }

    @Test
    fun `lets go of the recall field once the answer sent with the keyboard's done comes back a near miss`() {
        val shown: MutableState<ReviewUiState.Reviewing> = mutableStateOf(answeringRecall(typed = "shcool"))
        composeRule.setContent {
            MyGameTheme {
                ReviewScreen(
                    state = shown.value,
                    onIntent = { intent: ReviewIntent ->
                        if (intent == ReviewIntent.CheckTapped) {
                            shown.value = shown.value.copy(step = ReviewUiState.ReviewStep.Checking)
                        }
                    },
                    navigation = nowhere,
                )
            }
        }
        composeRule.onNode(hasSetTextAction()).performClick()
        composeRule.onNode(hasSetTextAction()).performImeAction()

        composeRule.runOnIdle { shown.value = shown.value.copy(step = ReviewUiState.ReviewStep.NearMiss) }

        composeRule.onNode(hasSetTextAction()).assertIsNotFocused()
    }

    private fun keyboardRequestOfRecallField(): EditorInfo {
        val hostView: View = drawRecall()
        composeRule.onNode(hasSetTextAction()).performClick()
        val keyboardRequest = EditorInfo()
        val connection: InputConnection? = composeRule.runOnIdle { hostView.onCreateInputConnection(keyboardRequest) }
        assertNotNull(connection)
        return keyboardRequest
    }

    private fun drawRecall(): View {
        var hostView: View? = null
        composeRule.setContent {
            hostView = LocalView.current
            MyGameTheme {
                ReviewScreen(state = answeringRecall(typed = ""), onIntent = { }, navigation = nowhere)
            }
        }
        composeRule.waitForIdle()
        return requireNotNull(hostView)
    }

    private fun answeringRecall(typed: String): ReviewUiState.Reviewing = ReviewUiState.Reviewing(
        walked = 0,
        dueCount = 1,
        card = ReviewUiState.ReviewCard.Recall(
            wordId = homeRecall.wordId,
            gloss = homeRecall.gloss,
            gappedFrame = homeRecall.gappedFrame,
            typed = typed,
            hint = null,
            openSpan = null,
            listen = quietListen,
        ),
        step = ReviewUiState.ReviewStep.Answering,
        isDealtFromStack = false,
    )
}
