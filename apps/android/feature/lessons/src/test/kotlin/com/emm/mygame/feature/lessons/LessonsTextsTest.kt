package com.emm.mygame.feature.lessons

import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.AnnotatedString
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.uitesting.outlinedDoorOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LessonsTextsTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val textOpens: MutableList<TextId> = mutableListOf()

    private val newerText: LearnerSnapshot.TextTitle = textTitleOf(id = "text-2", title = "The Farm Road")

    private val olderText: LearnerSnapshot.TextTitle = textTitleOf(id = "text-1", title = "A New Course")

    @Test
    fun `lists the open texts newest first`() {
        showLessonsOf(learnerOf(texts = listOf(newerText, olderText)))

        assertEquals(listOf("The Farm Road", "A New Course"), titlesInOrder())
    }

    @Test
    fun `shows no text list while no text is open`() {
        showLessonsOf(learnerOf(texts = emptyList()))

        composeRule.onAllNodesWithText("Para leer").assertCountEquals(0)
    }

    @Test
    fun `opens the text the player taps`() {
        showLessonsOf(learnerOf(texts = listOf(newerText, olderText)))

        composeRule.onNode(outlinedDoorOf("A New Course"), useUnmergedTree = true).performScrollTo().performClick()

        assertEquals(listOf(TextId("text-1")), textOpens)
    }

    private fun showLessonsOf(read: LearnerSnapshot) {
        val state: LessonsUiState = lessonsContentOf(read)
        composeRule.setContent {
            MyGameTheme {
                LessonsScreen(
                    state = state,
                    onIntent = {},
                    onLessonOpen = { _: LessonId -> },
                    onTextOpen = { text: TextId -> textOpens += text },
                    onReviewsOpen = {},
                )
            }
        }
    }

    private fun titlesInOrder(): List<String> = composeRule
        .onAllNodes(hasText("The Farm Road") or hasText("A New Course"), useUnmergedTree = true)
        .fetchSemanticsNodes()
        .flatMap { node: SemanticsNode -> node.config[SemanticsProperties.Text] }
        .map { title: AnnotatedString -> title.text }

    private fun textTitleOf(id: String, title: String): LearnerSnapshot.TextTitle =
        LearnerSnapshot.TextTitle(id = TextId(id), title = title, fromLesson = firstLesson)
}
