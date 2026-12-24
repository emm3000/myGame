package com.emm.mygame.feature.learning.tab

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.AnnotatedString
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.ReviewFormatCounts
import com.emm.mygame.core.testing.reviewsStepOf
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

@RunWith(RobolectricTestRunner::class)
class ReviewTabScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val opened: MutableList<String> = mutableListOf()

    private val intents: MutableList<ReviewTabIntent> = mutableListOf()

    private val navigation: ReviewTabNavigation = ReviewTabNavigation(
        onReviewsOpen = { opened += "reviews" },
        onTalkOpen = { opened += "talk" },
        onPracticeOpen = { opened += "practice" },
        onLessonOpen = { lesson -> opened += lesson.value },
        onTextOpen = { text -> opened += text.value },
        onHomeOpen = { opened += "home" },
    )

    private val caughtUp: LearnerNextStep = LearnerNextStep.CaughtUp(text = null)

    private val mixedFormats: ReviewFormatCounts = ReviewFormatCounts(recognition = 3, recall = 13, sentence = 8)

    @Test
    fun `the reviews due are counted, and their button starts them`() {
        show(learnerOf(reviewsStepOf(count = 3)))

        composeRule.onNode(hasText("Repasos pendientes: 3") and isHeading()).assertExists()
        tap("Empezar los repasos")

        assertEquals(listOf("reviews"), opened)
    }

    @Test
    fun `with unread words, the button opens their lesson first`() {
        show(learnerOf(reviewsStepOf(count = 5, readFirst = listOf(unreadLesson))))

        tap("Leer las palabras")

        assertEquals(listOf("lesson-68"), opened)
    }

    @Test
    fun `with more than five due, one line counts three formats`() {
        show(learnerOf(reviewsStepOf(count = 24, formats = mixedFormats)))

        composeRule.onNode(hasText("3 de oído, 13 para escribir y 8 de frase entera.")).assertExists()
    }

    @Test
    fun `with more than five due, one line counts two formats`() {
        val noneHeard: ReviewFormatCounts = ReviewFormatCounts(recognition = 0, recall = 6, sentence = 1)

        show(learnerOf(reviewsStepOf(count = 7, formats = noneHeard)))

        composeRule.onNode(hasText("6 para escribir y 1 de frase entera.")).assertExists()
    }

    @Test
    fun `with more than five due, one line counts one format`() {
        show(learnerOf(reviewsStepOf(count = 6)))

        composeRule.onNode(hasText("6 de oído.")).assertExists()
    }

    @Test
    fun `the formats are counted in English for a learner with no help language`() {
        show(learnerOf(reviewsStepOf(count = 24, formats = mixedFormats)), CopyLanguage(ScaffoldLanguage.None, english))

        composeRule.onNode(hasText("3 to hear, 13 to write, and 8 whole sentences.")).assertExists()
    }

    @Test
    fun `one whole sentence is counted in the singular`() {
        val oneSentence: ReviewFormatCounts = ReviewFormatCounts(recognition = 5, recall = 0, sentence = 1)

        show(learnerOf(reviewsStepOf(count = 6, formats = oneSentence)), CopyLanguage(ScaffoldLanguage.None, english))

        composeRule.onNode(hasText("5 to hear and 1 whole sentence.")).assertExists()
    }

    @Test
    fun `with none due, Review says when the next one is`() {
        show(learnerOf(caughtUp, nextDueAt = readInstant + 40.minutes))

        composeRule.onNode(hasText("No tienes repasos pendientes ahora.") and isHeading()).assertExists()
        composeRule.onNode(hasText("Siguiente repaso: 40\u00a0min")).assertExists()
        composeRule.onAllNodes(hasTestTag(INK_PILL)).assertCountEquals(0)
    }

    @Test
    fun `a learner with no word in review is sent Home`() {
        show(learnerOf(caughtUp))

        composeRule.onNode(hasText("Tus palabras llegan aquí cuando estudias una lección.")).assertExists()
        tap("Ir a Inicio")

        assertEquals(listOf("home"), opened)
    }

    @Test
    fun `every open text is reached from Review, newest first`() {
        show(learnerOf(reviewsStepOf(count = 2), texts = listOf(newestText, oldestText)))

        tap(newestText.title)
        tap(oldestText.title)

        assertEquals(listOf("text-72", "text-31"), opened)
        assertEquals(listOf(newestText.title, oldestText.title), textTitlesTopDown())
    }

    @Test
    fun `the open texts stay while no review is due`() {
        show(learnerOf(caughtUp, nextDueAt = readInstant + 40.minutes, texts = listOf(oldestText)))

        composeRule.onNode(hasText(oldestText.title) and hasClickAction()).assertExists()
    }

    @Test
    fun `no title stands over texts while none is open`() {
        show(learnerOf(reviewsStepOf(count = 2)))

        composeRule.onAllNodes(hasText("Para leer")).assertCountEquals(0)
    }

    @Test
    fun `a text's title is tagged English for a learner helped in Spanish`() {
        show(learnerOf(caughtUp, texts = listOf(newestText)))

        val title: AnnotatedString = composeRule.onNode(hasText(newestText.title)).fetchSemanticsNode()
            .config[SemanticsProperties.Text].single()

        assertEquals(listOf("en"), title.spanStyles.mapNotNull { span -> span.item.localeList?.get(0)?.language })
    }

    @Test
    fun `a screen reader finds the tab, its reviews and its texts by their headings`() {
        show(learnerOf(reviewsStepOf(count = 2), texts = listOf(newestText)))

        val headings: List<String> = composeRule.onAllNodes(isHeading()).fetchSemanticsNodes()
            .map { node -> node.config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString() }

        assertEquals(listOf("Repaso", "Repasos pendientes: 2", "Otra vez", "Para leer"), headings)
    }

    @Test
    fun `a failed read offers the retry`() {
        draw(ReviewTabUiState.Failed)

        tap("Volver a intentarlo")

        assertEquals(listOf<ReviewTabIntent>(ReviewTabIntent.RetryTapped), intents)
    }

    @Test
    fun `a talk is offered under the reviews and above the words to work on`() {
        val toWorkOn = ReviewTabUiState.ToWorkOn.Listed(
            words = listOf(ReviewTabUiState.MissedWord("deadline", missedCount = 4, reviewCount = 6)),
            keptCount = 0,
        )
        val read: LearnerSnapshot = learnerOf(reviewsStepOf(count = 2))
        draw(read.reviewTabAt(now = readInstant, gap = Duration.ZERO, toWorkOn = toWorkOn))

        val topDown: List<Float> = listOf("Repasos pendientes: 2", "Otra vez", "Habla de tu trabajo", "deadline")
            .map { line: String -> composeRule.onNode(hasText(line)).fetchSemanticsNode().positionInRoot.y }
        tap("Habla de tu trabajo")

        assertEquals(topDown.sorted(), topDown)
        composeRule.onNode(hasText("Lo mismo, tres veces. Menos de 3 minutos hablando.")).assertExists()
        assertEquals(listOf("talk"), opened)
    }

    @Test
    fun `a learner with no word studied is offered a talk`() {
        show(learnerOf(caughtUp))

        tap("Habla de tu trabajo")

        assertEquals(listOf("talk"), opened)
    }

    @Test
    fun `a failed read offers a talk under its notice`() {
        draw(ReviewTabUiState.Failed)

        tap("Habla de tu trabajo")

        assertEquals(listOf("talk"), opened)
    }

    @Test
    fun `no talk is offered while the reviews load`() {
        draw(ReviewTabUiState.Loading)

        composeRule.onAllNodes(hasText("Habla de tu trabajo")).assertCountEquals(0)
    }

    private fun textTitlesTopDown(): List<String> {
        val isText: SemanticsMatcher = hasClickAction() and (hasText(newestText.title) or hasText(oldestText.title))
        return composeRule.onAllNodes(isText).fetchSemanticsNodes()
            .sortedBy { node -> node.positionInRoot.y }
            .map { node -> node.config[SemanticsProperties.Text].single().text }
    }

    private fun tap(label: String) {
        composeRule.onNode(hasText(label) and hasClickAction()).performScrollTo().performClick()
    }

    private fun show(read: LearnerSnapshot, language: CopyLanguage = inSpanish) {
        draw(read.reviewTabAt(now = readInstant, gap = Duration.ZERO, toWorkOn = null), language)
    }

    private fun draw(state: ReviewTabUiState, language: CopyLanguage = inSpanish) {
        composeRule.setContent {
            MyGameTheme {
                ProvideCopyLanguage(language = language) {
                    ReviewTabScreen(state = state, onIntent = intents::add, navigation = navigation)
                }
            }
        }
    }

    private companion object {
        val english: ChromePhase = ChromePhase.English
        val inSpanish: CopyLanguage = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Scaffold)
    }
}
