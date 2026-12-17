package com.emm.mygame.feature.learning.reviews.sitting

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.words.LearnerWords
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

    private fun drawMissedCoffee(shown: ReviewUiState.ShownWord?, gloss: String = "café") {
        val coffee = ReviewUiState.MissedWord(
            id = coffeeRecall.wordId,
            word = "coffee",
            gloss = gloss,
            shown = shown,
            remaining = 10.minutes,
            dueAt = firstReadAt + 10.minutes,
        )
        val end = ReviewUiState.NothingDue(
            dueAt = firstReadAt + 10.minutes,
            isReviewDue = false,
            sitting = ReviewUiState.SittingEnd(firstTryCount = 0, answeredCount = 1, missed = listOf(coffee)),
            wayOn = ReviewUiState.EndWayOn.Home,
        )
        composeRule.setContent {
            MyGameTheme { ReviewScreen(state = end, onIntent = {}, navigation = nowhere) }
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

    private companion object {
        const val SENTENCE: String = "He drinks coffee at nine."
    }
}
