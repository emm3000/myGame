package com.emm.mygame.feature.learning.tab

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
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
import com.emm.mygame.core.model.learning.words.LearnerWords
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
import org.robolectric.annotation.Config
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

@RunWith(RobolectricTestRunner::class)
class WordsToWorkOnScreenTest {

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

    private val button: SemanticsMatcher = hasText("Practicar estas palabras") and hasClickAction()

    private val fourShown: LearnerWords = learnerWordsOf(deadline, reason, bug, schedule, keptCount = 2)

    private fun show(words: LearnerWords, language: CopyLanguage = inSpanish, nextStep: LearnerNextStep = noneDue) {
        draw(words.toWorkOnShown(), language, nextStep)
    }

    private fun draw(
        toWorkOn: ReviewTabUiState.ToWorkOn?,
        language: CopyLanguage = inSpanish,
        nextStep: LearnerNextStep = noneDue,
    ) {
        composeRule.setContent { Review(toWorkOn, language, nextStep) }
    }

    @Composable
    private fun Review(toWorkOn: ReviewTabUiState.ToWorkOn?, language: CopyLanguage, nextStep: LearnerNextStep) {
        val state: ReviewTabUiState = learnerOf(nextStep, nextDueAt = readInstant + 9.hours, texts = listOf(newestText))
            .reviewTabAt(now = readInstant, gap = Duration.ZERO, toWorkOn = toWorkOn)
        MyGameTheme {
            ProvideCopyLanguage(language = language) {
                ReviewTabScreen(state = state, onIntent = intents::add, navigation = navigation)
            }
        }
    }

    private fun drawnCount(line: String): Int =
        composeRule.onAllNodes(hasText(line), useUnmergedTree = true).fetchSemanticsNodes().size

    private fun topOf(line: String): Float =
        composeRule.onNode(hasText(line), useUnmergedTree = true).fetchSemanticsNode().positionInRoot.y

    @Test
    fun `with some words shown, Review draws the first three, the button, and how many more are kept`() {
        show(fourShown)

        assertEquals(
            listOf(1, 1, 1, 0, 1),
            listOf("deadline", "reason", "bug", "schedule", "2 más están cerca de su repaso").map(::drawnCount),
        )
        composeRule.onNode(button).performScrollTo().performClick()
        assertEquals(listOf("practice"), opened)
    }

    @Test
    fun `with every word to work on kept back, the tab says how many words to work on are close to their review`() {
        show(learnerWordsOf(keptCount = 2))

        composeRule.onNode(hasText("2 palabras para practicar están cerca de su repaso")).assertExists()
    }

    @Test
    fun `with every word to work on kept back, the count says in English what it counts`() {
        show(learnerWordsOf(keptCount = 2), inEnglish)

        composeRule.onNode(hasText("2 words to work on are close to their review")).assertExists()
    }

    @Test
    fun `the one word to work on kept back reads in the singular in Spanish`() {
        show(learnerWordsOf(keptCount = 1))

        composeRule.onNode(hasText("1 palabra para practicar está cerca de su repaso")).assertExists()
    }

    @Test
    fun `the one word to work on kept back reads in the singular in English`() {
        show(learnerWordsOf(keptCount = 1), inEnglish)

        composeRule.onNode(hasText("1 word to work on is close to its review")).assertExists()
    }

    @Test
    fun `with every word to work on kept back, no title, no word and no button`() {
        show(learnerWordsOf(keptCount = 2))

        composeRule.onAllNodes(hasText("Palabras para practicar")).assertCountEquals(0)
        composeRule.onAllNodes(hasText("La fallaste", substring = true)).assertCountEquals(0)
        composeRule.onAllNodes(button).assertCountEquals(0)
    }

    @Test
    fun `with none, no block`() {
        show(learnerWordsOf())

        composeRule.onAllNodes(hasText("Palabras para practicar")).assertCountEquals(0)
        composeRule.onAllNodes(hasText("cerca de su repaso", substring = true)).assertCountEquals(0)
        composeRule.onAllNodes(button).assertCountEquals(0)
    }

    @Test
    fun `with none kept, no line counts the kept ones`() {
        show(learnerWordsOf(deadline))

        composeRule.onNode(button).assertExists()
        composeRule.onAllNodes(hasText("cerca de su repaso", substring = true)).assertCountEquals(0)
    }

    @Test
    fun `each word says how often it was missed, in one stop for a screen reader`() {
        show(fourShown)

        composeRule.onNode(hasText("deadline") and hasText("La fallaste 4 de las últimas 6 veces.")).assertExists()
        composeRule.onNode(hasText("reason") and hasText("La fallaste 3 de las últimas 5 veces.")).assertExists()
    }

    @Test
    fun `the misses are counted in English for a learner with no help language`() {
        show(fourShown, inEnglish)

        composeRule.onNode(hasText("You missed it 4 of the last 6 times.")).assertExists()
    }

    @Test
    fun `one more word kept reads in the singular in Spanish`() {
        show(learnerWordsOf(deadline, keptCount = 1))

        composeRule.onNode(hasText("1 más está cerca de su repaso")).assertExists()
    }

    @Test
    fun `one more word kept reads in the singular in English`() {
        show(learnerWordsOf(deadline, keptCount = 1), inEnglish)

        composeRule.onNode(hasText("1 more is close to its review")).assertExists()
    }

    @Test
    fun `the title over the words is a heading`() {
        show(fourShown)

        composeRule.onNode(hasText("Palabras para practicar") and isHeading()).assertExists()
    }

    @Test
    fun `a word to work on is tagged English for a learner helped in Spanish`() {
        show(fourShown)

        val word: AnnotatedString = composeRule.onNode(hasText("deadline"), useUnmergedTree = true).fetchSemanticsNode()
            .config[SemanticsProperties.Text].single()

        assertEquals(listOf("en"), word.spanStyles.mapNotNull { span -> span.item.localeList?.get(0)?.language })
    }

    @Test
    fun `the words stand under the reviews and over the texts`() {
        show(fourShown)

        val lines: List<String> =
            listOf("No tienes repasos pendientes ahora.", "Palabras para practicar", "deadline", "reason", "Para leer")

        assertEquals(lines, lines.sortedBy(::topOf))
    }

    @Test
    fun `a read of the words that fails says so where the list stood, with a way to try again`() {
        draw(ReviewTabUiState.ToWorkOn.Unreachable)

        val lines: List<String> =
            listOf("No tienes repasos pendientes ahora.", "Palabras para practicar", FAILED_IN_SPANISH, "Para leer")
        assertEquals(lines, lines.sortedBy(::topOf))
        composeRule.onNode(hasText("Volver a intentarlo") and hasClickAction()).performScrollTo().performClick()
        assertEquals(listOf<ReviewTabIntent>(ReviewTabIntent.RetryTapped), intents)
    }

    @Test
    fun `a read of the words that fails says so in English, with a way to try again`() {
        draw(ReviewTabUiState.ToWorkOn.Unreachable, inEnglish)

        composeRule.onNode(hasText("We could not reach the server. Try again in a moment.")).assertExists()
        composeRule.onNode(hasText("Try again") and hasClickAction()).assertExists()
    }

    @Test
    fun `nothing above the words moves when their read fails`() {
        var toWorkOn: ReviewTabUiState.ToWorkOn? by mutableStateOf(fourShown.toWorkOnShown())
        composeRule.setContent { Review(toWorkOn, inSpanish, noneDue) }
        val above: List<String> = listOf("Repaso", "No tienes repasos pendientes ahora.", "Palabras para practicar")
        val before: List<Float> = above.map(::topOf)

        toWorkOn = ReviewTabUiState.ToWorkOn.Unreachable
        composeRule.waitForIdle()

        assertEquals(before, above.map(::topOf))
    }

    @Test
    fun `words being read again are announced and none is drawn`() {
        draw(ReviewTabUiState.ToWorkOn.Reading)

        composeRule.onNode(hasContentDescription("Estamos leyendo tus palabras…")).assertExists()
        composeRule.onAllNodes(button).assertCountEquals(0)
    }

    @Test
    fun `the practice is the one filled button while no review is due`() {
        show(fourShown)

        composeRule.onNode(hasTestTag(INK_PILL)).assertExists()
        composeRule.onNode(hasTestTag(INK_PILL) and button).assertExists()
    }

    @Test
    fun `the reviews keep the one filled button while some are due`() {
        show(fourShown, nextStep = reviewsStepOf(count = 2))

        composeRule.onNode(hasTestTag(INK_PILL) and hasText("Empezar los repasos")).assertExists()
        composeRule.onNode(button).assertExists()
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `the practice's button is reached at font scale 2 on a 360 by 640 window`() {
        show(fourShown)

        composeRule.onNode(button).performScrollTo().assertIsDisplayed()
    }

    private companion object {
        val inSpanish: CopyLanguage = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Scaffold)
        val inEnglish: CopyLanguage = CopyLanguage(ScaffoldLanguage.None, ChromePhase.English)
        const val FAILED_IN_SPANISH: String =
            "No hemos podido hablar con el servidor. Vuelve a intentarlo en un momento."
        val noneDue: LearnerNextStep = LearnerNextStep.CaughtUp(text = null)
    }
}
