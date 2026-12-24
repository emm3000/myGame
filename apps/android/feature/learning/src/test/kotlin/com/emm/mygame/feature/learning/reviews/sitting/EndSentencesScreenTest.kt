package com.emm.mygame.feature.learning.reviews.sitting

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.unit.IntSize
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
import com.emm.mygame.feature.learning.words.LearnedWord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
class EndSentencesScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val shownCoffee: ReviewUiState.ShownWord =
        ReviewUiState.ShownWord(meaning = sentCoffee.meaning, sentence = sentCoffee.sentence)

    private val english: LocaleList = LocaleList("en")

    private val atEight: Instant = Instant.fromEpochMilliseconds(
        LocalDateTime.of(2026, 12, 23, 8, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
    )

    private fun drawLearned(vararg learned: LearnedWord, language: CopyLanguage? = null) {
        draw(endWithNoneMissed(wordCount = 2).copy(learned = learned.toList()), language)
    }

    private fun drawMissedCoffee(
        shown: ReviewUiState.ShownWord?,
        word: String? = "coffee",
        gloss: String = "café",
        language: CopyLanguage? = null,
        rowCount: Int = 1,
    ): MutableState<ReviewUiState.NothingDue> {
        val coffee = ReviewUiState.MissedWord(
            id = coffeeRecall.wordId,
            word = word,
            gloss = gloss,
            shown = shown,
            remaining = 10.minutes,
            dueAt = firstReadAt + 10.minutes,
        )
        val missed: List<ReviewUiState.MissedWord> = List(rowCount) { coffee }
        return draw(endWithNoneMissed(wordCount = rowCount).copy(firstTryCount = 0, missed = missed), language)
    }

    private fun withholdCoffee(end: MutableState<ReviewUiState.NothingDue>) {
        composeRule.runOnIdle {
            val sitting: ReviewUiState.SittingEnd = checkNotNull(end.value.sitting)
            val withheld: List<ReviewUiState.MissedWord> =
                sitting.missed.map { missed -> missed.copy(word = null, shown = null) }
            end.value = end.value.copy(sitting = sitting.copy(missed = withheld))
        }
        composeRule.onAllNodes(hasText("coffee", substring = true), useUnmergedTree = true).assertCountEquals(0)
    }

    private fun returnCoffeeIn(end: MutableState<ReviewUiState.NothingDue>, wait: Duration) {
        composeRule.runOnIdle {
            val sitting: ReviewUiState.SittingEnd = checkNotNull(end.value.sitting)
            val waiting: ReviewUiState.MissedWord = sitting.missed.single().copy(remaining = wait, dueAt = atEight)
            end.value = end.value.copy(sitting = sitting.copy(missed = listOf(waiting)))
        }
        composeRule.waitForIdle()
    }

    private fun goHomePosition(): Offset =
        composeRule.onNode(hasText("Ir a Inicio", substring = true)).fetchSemanticsNode().positionInRoot

    private fun missedRowSize(): IntSize = composeRule.onNode(hasText("café")).fetchSemanticsNode().size

    private fun draw(
        sitting: ReviewUiState.SittingEnd,
        language: CopyLanguage? = null,
    ): MutableState<ReviewUiState.NothingDue> {
        val end: MutableState<ReviewUiState.NothingDue> = mutableStateOf(
            ReviewUiState.NothingDue(
                dueAt = firstReadAt + 10.minutes,
                isReviewDue = false,
                sitting = sitting,
                wayOn = ReviewUiState.EndWayOn.Home,
                isTalkOffered = false,
            ),
        )
        composeRule.setContent {
            ProvideCopyLanguage(language = language) {
                MyGameTheme { ReviewScreen(state = end.value, onIntent = {}, navigation = nowhere) }
            }
        }
        return end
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
    fun `a missed word that comes due keeps the height of its row`() {
        val end: MutableState<ReviewUiState.NothingDue> = drawMissedCoffee(shown = null)
        val whileNotDue: IntSize = missedRowSize()

        withholdCoffee(end)

        assertEquals(whileNotDue, missedRowSize())
    }

    @Test
    fun `a missed word that comes due with its sentence shown keeps the height of its row`() {
        val end: MutableState<ReviewUiState.NothingDue> = drawMissedCoffee(shownCoffee)
        val whileNotDue: IntSize = missedRowSize()

        withholdCoffee(end)

        assertEquals(whileNotDue, missedRowSize())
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
    fun `a missed word's gloss carries its language under none`() {
        val none = CopyLanguage(ScaffoldLanguage.None, ChromePhase.English)
        drawMissedCoffee(shown = null, gloss = "a hot drink", language = none)

        assertEquals("a hot drink", drawn("a hot drink").wordsOf { style -> style.localeList == english })
    }

    @Test
    fun `a missed word's gloss carries its language under es`() {
        val spanish = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Scaffold)
        drawMissedCoffee(shown = null, language = spanish)

        assertEquals("café", drawn("café").wordsOf { style -> style.localeList == LocaleList("es") })
    }

    @Test
    fun `a missed word's gloss carries no language while the scaffold is unknown`() {
        drawMissedCoffee(shown = null)

        assertEquals("", drawn("café").wordsOf { style -> style.localeList != null })
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `nothing moves when a missed word's tomorrow becomes today`() {
        val both = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Both)
        val end: MutableState<ReviewUiState.NothingDue> = drawMissedCoffee(shownCoffee, language = both)
        returnCoffeeIn(end, 10.hours)
        composeRule.onNode(hasText("mañana", substring = true), useUnmergedTree = true).assertExists()
        val beforeMidnight: Pair<IntSize, Offset> = missedRowSize() to goHomePosition()

        returnCoffeeIn(end, 8.hours)

        composeRule.onAllNodes(hasText("mañana", substring = true), useUnmergedTree = true).assertCountEquals(0)
        assertEquals(beforeMidnight, missedRowSize() to goHomePosition())
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 1.0f)
    fun `nothing moves at the foot of the end when its missed words come due`() {
        val both = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Both)
        val end: MutableState<ReviewUiState.NothingDue> = drawMissedCoffee(shownCoffee, language = both, rowCount = 6)
        val unscrolled: Offset = goHomePosition()
        composeRule.onNode(hasText("Ir a Inicio", substring = true)).performScrollTo()
        val atTheFoot: Offset = goHomePosition()
        assertNotEquals(unscrolled, atTheFoot)

        withholdCoffee(end)

        assertEquals(atTheFoot, goHomePosition())
    }

    @Test
    fun `each word learned is an achievement of its own, with its sentence`() {
        drawLearned(
            LearnedWord(word = "coffee", sentence = sentCoffee.sentence),
            LearnedWord(word = "home", sentence = null),
        )

        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SEAL), useUnmergedTree = true).assertCountEquals(2)
        listOf("coffee", SENTENCE, "home").forEach { line: String ->
            composeRule.onNode(exactly(line), useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun `the words learned are under a heading`() {
        drawLearned(LearnedWord(word = "coffee", sentence = null))

        composeRule.onNode(exactly("Aprendidas") and isHeading()).assertExists()
    }

    @Test
    fun `the words learned are headed in English for a learner with no help language`() {
        drawLearned(
            LearnedWord(word = "coffee", sentence = null),
            language = CopyLanguage(ScaffoldLanguage.None, ChromePhase.English),
        )

        composeRule.onNode(exactly("Learned") and isHeading()).assertExists()
    }

    @Test
    fun `a learned word is read aloud as English`() {
        drawLearned(LearnedWord(word = "coffee", sentence = null))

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
