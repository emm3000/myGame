package com.emm.mygame.feature.learning.reviews

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.placement.ChoiceId
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ReviewMissedAnswerTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val missedRecall: ReviewUiState.Reviewing = dealtSchool.copy(
        card = (reviewCardOf(homeRecall, quietListen) as ReviewUiState.ReviewCard.Recall).copy(typed = "house"),
        step = ReviewUiState.ReviewStep.Wrong(correct = "home"),
        isDealtFromStack = false,
    )

    private val missedRecognition: ReviewUiState.Reviewing = dealtSchool.copy(
        card = (reviewCardOf(schoolRecognition, quietListen) as ReviewUiState.ReviewCard.Recognition)
            .copy(chosen = ChoiceId("0a1b2c3d"), isShown = true),
        step = ReviewUiState.ReviewStep.Wrong(correct = "escuela"),
        isDealtFromStack = false,
    )

    @Test
    fun `a missed recall draws the typed word only in its field`() {
        draw(missedRecall)

        composeRule.onAllNodes(hasText("house", substring = true)).assertCountEquals(1)
        composeRule.onNode(hasText("house") and hasContentDescription("Tu respuesta en inglés")).assertExists()
    }

    @Test
    fun `the field of a missed recall takes no more typing`() {
        draw(missedRecall)

        composeRule.onNode(hasContentDescription("Tu respuesta en inglés"))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.SetText))
    }

    @Test
    fun `a missed recognition draws the chosen meaning only in its row`() {
        draw(missedRecognition)

        composeRule.onAllNodes(hasText("dinero", substring = true)).assertCountEquals(1)
    }

    @Test
    fun `a missed recognition keeps its chosen row marked`() {
        draw(missedRecognition)

        composeRule.onNodeWithText("dinero").assertIsSelected()
    }

    @Test
    fun `TalkBack announces a missed recall with its right form`() {
        draw(missedRecall)

        assertAnnounced("No es correcto.", "La correcta: home", "Esta palabra volverá en unos minutos.")
    }

    @Test
    fun `TalkBack announces a missed recognition with its right meaning`() {
        draw(missedRecognition)

        assertAnnounced("No es correcto.", "La correcta: escuela", "Esta palabra volverá en unos minutos.")
    }

    private fun assertAnnounced(vararg lines: String) {
        val isAnnounced: SemanticsMatcher =
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        composeRule.onNode(lines.fold(isAnnounced) { matcher, line -> matcher and hasText(line) }).assertExists()
    }

    private fun draw(state: ReviewUiState) {
        composeRule.setContent {
            MyGameTheme { ReviewScreen(state = state, onIntent = {}, navigation = nowhere) }
        }
    }
}
