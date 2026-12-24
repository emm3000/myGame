package com.emm.mygame.feature.learning.reviews

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.intl.LocaleList
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.DueReview
import com.emm.mygame.core.model.learning.ReviewChoice
import com.emm.mygame.core.model.placement.ChoiceId
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import com.emm.mygame.feature.learning.reviews.sentence.recallingSentence
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ReviewCueLanguageTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val noScaffold: CopyLanguage = CopyLanguage(ScaffoldLanguage.None, ChromePhase.English)

    private val spanishScaffold: CopyLanguage = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.English)

    private val defined: DueReview.Recall = homeRecall.copy(gloss = "the place where you live")

    @Test
    fun `the recall's cue carries its gloss's language under none`() {
        show(noScaffold, reviewing(defined))

        assertEquals(listOf(LocaleList("en")), localesOf(defined.gloss))
    }

    @Test
    fun `the recall's cue carries its gloss's language under es`() {
        show(spanishScaffold, reviewing(homeRecall))

        assertEquals(listOf(LocaleList("es")), localesOf(homeRecall.gloss))
    }

    @Test
    fun `the recall's cue carries no language while the scaffold is unknown`() {
        show(language = null, reviewing(homeRecall))

        assertEquals(emptyList<LocaleList>(), localesOf(homeRecall.gloss))
    }

    @Test
    fun `a sentence's cue carries its gloss's language while it is written`() {
        show(spanishScaffold, recallingSentence(stage = ReviewUiState.SentenceStage.Writing))

        assertEquals(listOf(LocaleList("es")), localesOf("casa"))
    }

    @Test
    fun `the recognition's cue is English under es`() {
        val recognizing: ReviewUiState.Reviewing = reviewing(schoolRecognition)
        val shown: ReviewUiState.ReviewCard =
            (recognizing.card as ReviewUiState.ReviewCard.Recognition).copy(isShown = true)

        show(spanishScaffold, recognizing.copy(card = shown))

        assertEquals(listOf(LocaleList("en")), localesOf(schoolRecognition.word))
    }

    @Test
    fun `each choice of a recognition carries its gloss's language under none`() {
        val definitions: List<String> = listOf("coins and bills", "the place where children learn")

        show(noScaffold, reviewing(recognitionOf(definitions)))

        assertEquals(definitions.map { listOf(LocaleList("en")) }, definitions.map(::localesOf))
    }

    @Test
    fun `each choice of a recognition carries its gloss's language under es`() {
        val glosses: List<String> = listOf("dinero", "escuela")

        show(spanishScaffold, reviewing(recognitionOf(glosses)))

        assertEquals(glosses.map { listOf(LocaleList("es")) }, glosses.map(::localesOf))
    }

    @Test
    fun `a recognition's choices carry no language while the scaffold is unknown`() {
        val glosses: List<String> = listOf("dinero", "escuela")

        show(language = null, reviewing(recognitionOf(glosses)))

        assertEquals(glosses.map { emptyList<LocaleList>() }, glosses.map(::localesOf))
    }

    @Test
    fun `the line of a wrong choice carries the language of both glosses under none`() {
        show(noScaffold, wrongChoiceOf(chosen = "coins and bills", correct = "the place where children learn"))

        assertEquals(
            listOf("coins and bills" to LocaleList("en"), "the place where children learn" to LocaleList("en")),
            taggedIn("Your answer: coins and bills") + taggedIn("The right answer: the place where children learn"),
        )
    }

    @Test
    fun `the line of a wrong choice carries the language of both glosses under es`() {
        show(spanishScaffold, wrongChoiceOf(chosen = "dinero", correct = "escuela"))

        assertEquals(
            listOf("dinero" to LocaleList("es"), "escuela" to LocaleList("es")),
            taggedIn("Tu respuesta: dinero") + taggedIn("La correcta: escuela"),
        )
    }

    @Test
    fun `the line of a wrong choice carries no language while the scaffold is unknown`() {
        show(language = null, wrongChoiceOf(chosen = "dinero", correct = "escuela"))

        assertEquals(
            emptyList<Pair<String, LocaleList>>(),
            taggedIn("Tu respuesta: dinero") + taggedIn("La correcta: escuela"),
        )
    }

    @Test
    fun `the line of a wrong recall is not read as a gloss under es`() {
        val recall: ReviewUiState.ReviewCard =
            (reviewing(homeRecall).card as ReviewUiState.ReviewCard.Recall).copy(typed = "house")
        val wrong = ReviewUiState.ReviewStep.Wrong(correct = "home")

        show(spanishScaffold, reviewing(homeRecall).copy(card = recall, step = wrong))

        val spanish: List<Pair<String, LocaleList>> =
            (taggedIn("Tu respuesta: house") + taggedIn("La correcta: home"))
                .filter { (_, locales: LocaleList) -> locales == LocaleList("es") }
        assertEquals(emptyList<Pair<String, LocaleList>>(), spanish)
    }

    private fun wrongChoiceOf(chosen: String, correct: String): ReviewUiState.Reviewing {
        val recognizing: ReviewUiState.Reviewing = reviewing(recognitionOf(listOf(chosen, correct)))
        val answered: ReviewUiState.ReviewCard =
            (recognizing.card as ReviewUiState.ReviewCard.Recognition).copy(chosen = ChoiceId(chosen), isShown = true)
        return recognizing.copy(card = answered, step = ReviewUiState.ReviewStep.Wrong(correct = correct))
    }

    private fun recognitionOf(glosses: List<String>): DueReview.Recognition = schoolRecognition.copy(
        choices = glosses.map { gloss: String -> ReviewChoice(id = ChoiceId(gloss), gloss = gloss) },
    )

    private fun reviewing(review: DueReview): ReviewUiState.Reviewing = ReviewUiState.Reviewing(
        walked = 0,
        dueCount = 1,
        card = reviewCardOf(review, quietListen),
        step = ReviewUiState.ReviewStep.Answering,
        isDealtFromStack = false,
    )

    private fun show(language: CopyLanguage?, state: ReviewUiState) {
        composeRule.setContent {
            ProvideCopyLanguage(language = language) {
                MyGameTheme { ReviewScreen(state = state, onIntent = {}, navigation = nowhere) }
            }
        }
    }

    private fun localesOf(cue: String): List<LocaleList> = taggedIn(cue).map { (_, locales: LocaleList) -> locales }

    private fun taggedIn(line: String): List<Pair<String, LocaleList>> {
        val drawn: AnnotatedString = composeRule.onNode(hasText(line), useUnmergedTree = true)
            .fetchSemanticsNode()
            .config[SemanticsProperties.Text]
            .single()
        return drawn.spanStyles.mapNotNull { span: AnnotatedString.Range<SpanStyle> ->
            span.item.localeList?.let { locales: LocaleList -> drawn.text.substring(span.start, span.end) to locales }
        }
    }
}
