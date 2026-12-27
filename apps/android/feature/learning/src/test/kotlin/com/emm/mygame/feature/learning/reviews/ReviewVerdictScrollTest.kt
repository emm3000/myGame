package com.emm.mygame.feature.learning.reviews

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.ReviewChoice
import com.emm.mygame.core.model.placement.ChoiceId
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
class ReviewVerdictScrollTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val lessonMeanings: List<ReviewChoice> =
        listOf("escuela", "dinero", "comida", "trabajar", "hogar").map { gloss: String ->
            ReviewChoice(id = ChoiceId(gloss), gloss = gloss)
        }

    private val heardFirst: ReviewUiState.Reviewing = dealtSchool.copy(
        card = (dealtSchool.card as ReviewUiState.ReviewCard.Recognition).copy(
            frame = plainFrame("Let's put up the schedule in the office, where everybody can see it."),
            choices = lessonMeanings,
            chosen = lessonMeanings.first().id,
            isShown = false,
        ),
        isDealtFromStack = false,
    )

    private val shownRecognition: ReviewUiState.Reviewing = heardFirst.copy(
        card = (heardFirst.card as ReviewUiState.ReviewCard.Recognition).copy(isShown = true),
    )

    private val typedRecall: ReviewUiState.Reviewing = heardFirst.copy(
        card = (reviewCardOf(homeRecall, quietListen) as ReviewUiState.ReviewCard.Recall).copy(typed = "home"),
    )

    private val right: ReviewUiState.ReviewStep = ReviewUiState.ReviewStep.Correct(retainedLesson = null)

    private val wrong: ReviewUiState.ReviewStep = ReviewUiState.ReviewStep.Wrong(correct = "home")

    @Test
    fun `a right answer to a card heard first is revealed together with its button`() {
        rateFromTheCheck(heardFirst, right)

        composeRule.assertWhollyInView("Correcto.")
        composeRule.assertWhollyInView("Siguiente")
    }

    @Test
    fun `a right answer to a recognition already shown is revealed together with its button`() {
        rateFromTheCheck(shownRecognition, right)

        composeRule.assertWhollyInView("Siguiente")
    }

    @Test
    @Config(qualifiers = "+w360dp-h480dp")
    fun `a right recall sent from the top of the page is revealed together with its button`() {
        val shown: MutableState<ReviewUiState> = draw(typedRecall)

        rate(shown, typedRecall, right)

        composeRule.assertWhollyInView("Siguiente")
    }

    @Test
    fun `a right recall whose button is already in view leaves the page where it was`() {
        val shown: MutableState<ReviewUiState> = draw(typedRecall)
        val beforeTheCheck: Float = pageScroll()

        rate(shown, typedRecall, right)

        composeRule.assertWhollyInView("Siguiente")
        assertEquals(beforeTheCheck, pageScroll())
    }

    @Test
    fun `a wrong recall is revealed together with its button`() {
        rateFromTheCheck(typedRecall, wrong)

        composeRule.assertWhollyInView("Siguiente")
    }

    @Test
    fun `a right recall that shows its whole sentence is revealed together with its button`() {
        rateFromTheCheck(typedRecall, ReviewUiState.ReviewStep.Correct(retainedLesson = null, frame = LONG_FRAME))

        composeRule.assertWhollyInView("Siguiente")
    }

    @Test
    fun `a wrong recall that shows its whole sentence is revealed together with its button`() {
        rateFromTheCheck(typedRecall, ReviewUiState.ReviewStep.Wrong(correct = "home", frame = LONG_FRAME))

        composeRule.assertWhollyInView("Siguiente")
    }

    @Test
    fun `a wrong answer to a card heard first is revealed together with its button`() {
        rateFromTheCheck(heardFirst, wrong)

        composeRule.assertWhollyInView("Siguiente")
    }

    @Test
    fun `a close recall is revealed together with its button`() {
        rateFromTheCheck(typedRecall, ReviewUiState.ReviewStep.Close)

        composeRule.assertWhollyInView("Siguiente")
    }

    @Test
    fun `the verdict that names a retained lesson is revealed together with its button`() {
        rateFromTheCheck(typedRecall, retaining("put up", "schedule", "office"))

        composeRule.assertWhollyInView("Siguiente")
    }

    @Test
    fun `a right recall that shows its whole sentence over a retained lesson is revealed together with its button`() {
        rateFromTheCheck(typedRecall, retaining("put up", "schedule", "office").copy(frame = LONG_FRAME))

        composeRule.assertWhollyInView("Siguiente")
    }

    @Test
    fun `a verdict taller than the page leaves its button in view`() {
        rateFromTheCheck(typedRecall, retaining(*Array(MORE_WORDS_THAN_FIT) { "appointment" }))

        composeRule.assertWhollyInView("Siguiente")
    }

    private fun pageScroll(): Float = composeRule.onNode(hasScrollAction())
        .fetchSemanticsNode()
        .config[SemanticsProperties.VerticalScrollAxisRange]
        .value()

    private fun rateFromTheCheck(reviewing: ReviewUiState.Reviewing, verdict: ReviewUiState.ReviewStep) {
        val shown: MutableState<ReviewUiState> = draw(reviewing)
        composeRule.onNode(wayOn("Comprobar")).performScrollTo()
        rate(shown, reviewing, verdict)
    }

    private fun retaining(vararg words: String): ReviewUiState.ReviewStep.Correct = ReviewUiState.ReviewStep.Correct(
        retainedLesson = ReviewUiState.RetainedLesson(number = 73, words = words.toList()),
    )

    private fun draw(state: ReviewUiState): MutableState<ReviewUiState> {
        val drawn: MutableState<ReviewUiState> = mutableStateOf(state)
        composeRule.setContent {
            MyGameTheme { ReviewScreen(state = drawn.value, onIntent = {}, navigation = nowhere) }
        }
        composeRule.waitForIdle()
        return drawn
    }

    private fun rate(
        shown: MutableState<ReviewUiState>,
        reviewing: ReviewUiState.Reviewing,
        verdict: ReviewUiState.ReviewStep,
    ) {
        composeRule.runOnIdle { shown.value = reviewing.copy(step = verdict) }
        composeRule.waitForIdle()
    }

    private companion object {
        const val MORE_WORDS_THAN_FIT: Int = 24

        const val LONG_FRAME: String = "Let's put up the schedule in the office, where everybody can see it."
    }
}
