package com.emm.mygame.feature.learning.reviews.sitting

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import com.emm.mygame.core.designsystem.art.SEAL
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import com.emm.mygame.feature.learning.reviews.ReviewScreen
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import com.emm.mygame.feature.learning.reviews.coffeeRecall
import com.emm.mygame.feature.learning.reviews.firstReadAt
import com.emm.mygame.feature.learning.reviews.nowhere
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EndSentencesScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val shownCoffee: ReviewUiState.ShownWord =
        ReviewUiState.ShownWord(meaning = sentCoffee.meaning, sentence = sentCoffee.sentence)

    private val english: LocaleList = LocaleList("en")

    private fun drawLearned(vararg learned: ReviewUiState.LearnedWord, language: CopyLanguage? = null) {
        draw(endWithNoneMissed(wordCount = 2).copy(learned = learned.toList()), language)
    }

    private fun drawMissedCoffee(
        shown: ReviewUiState.ShownWord?,
        word: String? = "coffee",
        gloss: String = "café",
    ) {
        val coffee = ReviewUiState.MissedWord(
            id = coffeeRecall.wordId,
            word = word,
            gloss = gloss,
            shown = shown,
            remaining = 10.minutes,
            dueAt = firstReadAt + 10.minutes,
        )
        draw(endWithNoneMissed(wordCount = 1).copy(firstTryCount = 0, missed = listOf(coffee)))
    }

    private fun draw(sitting: ReviewUiState.SittingEnd, language: CopyLanguage? = null) {
        val end = ReviewUiState.NothingDue(
            dueAt = firstReadAt + 10.minutes,
            isReviewDue = false,
            sitting = sitting,
            wayOn = ReviewUiState.EndWayOn.Home,
        )
        composeRule.setContent {
            ProvideCopyLanguage(language = language) {
                MyGameTheme { ReviewScreen(state = end, onIntent = {}, navigation = nowhere) }
            }
        }
    }

    private fun drawn(line: String): AnnotatedString = composeRule.onNode(exactly(line), useUnmergedTree = true)
        .fetchSemanticsNode()
        .config[SemanticsProperties.Text]
        .single()

    private fun exactly(line: String): SemanticsMatcher = hasText(line, substring = false)

    private fun AnnotatedString.wordsOf(isWanted: (SpanStyle) -> Boolean): String =
        spanStyles.filter { range -> isWanted(range.item) }
            .joinToString(separator = "") { range -> text.substring(range.start, range.end) }

    @Test
    fun `a missed word that may be shown is read in its sentence`() {
        drawMissedCoffee(shownCoffee)

        composeRule.onNode(exactly(SENTENCE), useUnmergedTree = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `a missed word that may not be shown has its meaning and no sentence`() {
        drawMissedCoffee(shown = null)

        composeRule.onNode(exactly("café"), useUnmergedTree = true).assertExists()
        composeRule.onAllNodes(hasText("drinks", substring = true), useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun `a missed word that is due again is read aloud as its meaning and its return, and nothing else`() {
        drawMissedCoffee(shown = null, word = null)

        val row: List<String> = composeRule.onNode(hasText("café"))
            .fetchSemanticsNode()
            .config[SemanticsProperties.Text]
            .map(AnnotatedString::text)
        assertEquals("café", row.first())
        assertEquals(listOf("Siguiente repaso"), row.drop(1).map { line: String -> line.substringBefore(":") })
    }

    @Test
    fun `the missed word stands out in its sentence`() {
        drawMissedCoffee(shownCoffee)

        assertEquals("coffee", drawn(SENTENCE).wordsOf { style -> style.fontWeight == FontWeight.SemiBold })
    }

    @Test
    fun `the sentence is read aloud as English`() {
        drawMissedCoffee(shownCoffee)

        assertEquals(SENTENCE, drawn(SENTENCE).wordsOf { style -> style.localeList == english })
    }

    @Test
    fun `a meaning in English is read aloud as English`() {
        val meaning = LearnerWords.Meaning("a hot drink", WordSupport.Language.English)
        drawMissedCoffee(shownCoffee.copy(meaning = meaning), gloss = "a hot drink")

        assertEquals("a hot drink", drawn("a hot drink").wordsOf { style -> style.localeList == english })
    }

    @Test
    fun `each word learned is an achievement of its own, with its sentence`() {
        drawLearned(
            ReviewUiState.LearnedWord(word = "coffee", sentence = sentCoffee.sentence),
            ReviewUiState.LearnedWord(word = "home", sentence = null),
        )

        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SEAL), useUnmergedTree = true).assertCountEquals(2)
        listOf("coffee", SENTENCE, "home").forEach { line: String ->
            composeRule.onNode(exactly(line), useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun `the words learned are under a heading`() {
        drawLearned(ReviewUiState.LearnedWord(word = "coffee", sentence = null))

        composeRule.onNode(exactly("Aprendidas") and isHeading()).assertExists()
    }

    @Test
    fun `the words learned are headed in English for a learner with no help language`() {
        drawLearned(
            ReviewUiState.LearnedWord(word = "coffee", sentence = null),
            language = CopyLanguage(ScaffoldLanguage.None, ChromePhase.English),
        )

        composeRule.onNode(exactly("Learned") and isHeading()).assertExists()
    }

    @Test
    fun `a learned word is read aloud as English`() {
        drawLearned(ReviewUiState.LearnedWord(word = "coffee", sentence = null))

        assertEquals("coffee", drawn("coffee").wordsOf { style -> style.localeList == english })
    }

    @Test
    fun `with no word learned, nothing is headed as learned`() {
        drawMissedCoffee(shownCoffee)

        composeRule.onAllNodes(exactly("Aprendidas")).assertCountEquals(0)
    }

    private companion object {
        const val SENTENCE: String = "He drinks coffee at nine."
    }
}
