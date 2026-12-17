package com.emm.mygame.feature.lessons

import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import com.emm.mygame.core.designsystem.control.GO_OUTLINED_PILL
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot.WordStanding
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LessonPathTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val dateWords: Regex = Regex(
        """(?<!\p{L})(hoy|ayer|mañana|d[ií]as?|semanas?|mes(es)?|racha|today|tomorrow|yesterday|days?|weeks?|""" +
            """months?|streak)(?!\p{L})|\d{1,2}[:/]\d{1,2}""",
        RegexOption.IGNORE_CASE,
    )

    private val studiedWith: (List<WordStanding>) -> LearnerSnapshot = { standings: List<WordStanding> ->
        learnerOf(lessons = listOf(learnerLessonOf(isStudied = true, theme = "Greetings", standings = standings)))
    }

    private val secondLessonOpen: LearnerSnapshot.Lesson =
        learnerLessonOf(id = secondLesson, theme = "Messages to the team")

    private fun pathOf(studied: Int, read: Int, reviewed: Int, learned: Int, total: Int): List<String> = listOf(
        "Estudiadas $studied de $total",
        "Puedes leer $read de $total",
        "Puedes nombrar $reviewed de $total",
        "Aprendidas $learned de $total",
    )

    private fun shownPath(): List<String> =
        listOf("Estudiadas", "Puedes leer", "Puedes nombrar", "Aprendidas").map { label: String ->
            val step: SemanticsNode = composeRule.onNodeWithText(label).fetchSemanticsNode()
            textsOf(step).joinToString(separator = " ")
        }

    private fun textsOf(node: SemanticsNode): List<String> =
        node.config.getOrNull(SemanticsProperties.Text).orEmpty().map(AnnotatedString::text)

    private fun rowText(): String {
        val inTheRow: SemanticsMatcher = hasAnyAncestor(hasTestTag(LESSON_ROW))
        return composeRule.onAllNodes(inTheRow, useUnmergedTree = true).fetchSemanticsNodes()
            .flatMap(::textsOf)
            .joinToString(separator = " ")
    }

    private fun topOf(text: String): Dp = composeRule.onNodeWithText(text).getUnclippedBoundsInRoot().top

    private fun show(read: LearnerSnapshot) {
        val state: LessonsUiState = lessonsContentOf(read)
        composeRule.setContent {
            MyGameTheme {
                LessonsScreen(
                    state = state,
                    onIntent = { },
                    onLessonOpen = {},
                    onTextOpen = {},
                    onReviewsOpen = {},
                )
            }
        }
    }

    @Test
    fun `counts the words past each standing`() {
        show(
            studiedWith(
                listOf(
                    WordStanding.Recognize,
                    WordStanding.Recall,
                    WordStanding.Hold,
                    WordStanding.Hold,
                    WordStanding.Retained,
                ),
            ),
        )

        assertEquals(pathOf(studied = 5, read = 4, reviewed = 3, learned = 1, total = 5), shownPath())
    }

    @Test
    fun `leaves a held-out word out of the count`() {
        show(
            studiedWith(
                listOf(
                    WordStanding.NotStarted,
                    WordStanding.Recall,
                    WordStanding.Hold,
                    WordStanding.Hold,
                    WordStanding.Retained,
                ),
            ),
        )

        assertEquals(pathOf(studied = 4, read = 4, reviewed = 3, learned = 1, total = 4), shownPath())
    }

    @Test
    fun `counts a lesson with every word at recognize as only studied`() {
        show(studiedWith(List(size = 5) { WordStanding.Recognize }))

        assertEquals(pathOf(studied = 5, read = 0, reviewed = 0, learned = 0, total = 5), shownPath())
    }

    @Test
    fun `shows a word moved back after a wrong recall`() {
        show(studiedWith(List(size = 4) { WordStanding.Hold } + WordStanding.Recall))

        assertEquals(pathOf(studied = 5, read = 5, reviewed = 4, learned = 0, total = 5), shownPath())
    }

    @Test
    fun `fills every count with every word retained`() {
        show(studiedWith(List(size = 5) { WordStanding.Retained }))

        assertEquals(pathOf(studied = 5, read = 5, reviewed = 5, learned = 5, total = 5), shownPath())
    }

    @Test
    fun `shows no path with no lesson studied`() {
        show(learnerOf(lessons = listOf(learnerLessonOf(), secondLessonOpen)))

        composeRule.onAllNodesWithText("Estudiadas").assertCountEquals(0)
    }

    @Test
    fun `shows no date and no days away on the path`() {
        show(studiedWith(List(size = 5) { WordStanding.Hold }))

        val text: String = rowText()

        assertTrue(text, text.contains("Aprendidas"))
        assertFalse(text, dateWords.containsMatchIn(text))
    }

    @Test
    fun `draws no path on an unstudied lesson`() {
        val holdingWords: LearnerSnapshot.Lesson = learnerLessonOf(
            id = secondLesson,
            theme = "Messages to the team",
            standings = List(size = 2) { WordStanding.Recognize } + List(size = 3) { WordStanding.NotStarted },
        )
        show(learnerOf(lessons = listOf(learnerLessonOf(), holdingWords)))

        composeRule.onNodeWithText("Messages to the team").performScrollTo()
        composeRule.onAllNodesWithText("Estudiadas").assertCountEquals(0)
    }

    @Test
    fun `puts the next lesson first`() {
        show(learnerOf(lessons = listOf(learnerLessonOf(isStudied = true), secondLessonOpen)))

        val blockTop: Dp = topOf("Lección 2")
        val pillTop: Dp = composeRule.onNodeWithTag(GO_OUTLINED_PILL).getUnclippedBoundsInRoot().top
        assertTrue(blockTop < pillTop)
        assertTrue(pillTop < topOf("Lección 1"))
    }

    @Test
    fun `shows no link to the reviews when none is due`() {
        show(learnerOf(lessons = listOf(learnerLessonOf(isStudied = true), secondLessonOpen)))

        composeRule.onAllNodesWithText("Empezar los repasos").assertCountEquals(0)
        composeRule.onAllNodesWithText("Leer las palabras", substring = true).assertCountEquals(0)
    }
}
