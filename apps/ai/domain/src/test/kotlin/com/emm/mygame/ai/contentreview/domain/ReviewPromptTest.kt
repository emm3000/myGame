package com.emm.mygame.ai.contentreview.domain

import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptId
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ReviewPromptTest {
    @Test
    fun `a prompt fills each placeholder from the row`() {
        val template: String = "{{wordId}} {{word}}|{{frame}}|{{glossEs}}|{{definition}}|{{anchorFrame}}|{{filledGaps}}"

        val rendered: String = promptOf(template).render(homeRow())

        assertEquals(
            "lesson-1-1 home|When do you go ___?|hogar|the place where you live|This is my home.|" +
                "When do you go school?\nWhen do you go office?",
            rendered,
        )
    }

    @Test
    fun `a gloss and a definition the row leaves out render empty`() {
        val bareRow: WorksheetRow = homeRow().copy(glossEs = null, definition = null)

        assertEquals("[][]", promptOf("[{{glossEs}}][{{definition}}]").render(bareRow))
    }

    @Test
    fun `two examples that differ only in their label render the same text`() {
        val prompt: ReviewPrompt = promptOf("Is {{frame}} right for {{word}}?")
        val labelledOk: Example = example(id = "home-1", label = Verdict.Ok)
        val labelledGapFit: Example = example(id = "home-1", label = Verdict.GapFit)

        assertEquals(prompt.render(labelledOk.row), prompt.render(labelledGapFit.row))
    }

    @Test
    fun `a template naming the label is refused, since a prompt never reads it`() {
        val outcome: Outcome<ReviewPrompt> = ReviewPrompt.of(PromptId("content-review-1"), "{{word}} is {{label}}")

        assertEquals(Outcome.Failure(ContentReviewFailure.PlaceholderNotInRow("label")), outcome)
    }

    @Test
    fun `a template naming a placeholder the row lacks is refused with the placeholder named`() {
        val outcome: Outcome<ReviewPrompt> = ReviewPrompt.of(PromptId("content-review-1"), "{{word}} means {{gloss}}")

        assertEquals(Outcome.Failure(ContentReviewFailure.PlaceholderNotInRow("gloss")), outcome)
    }

    @Test
    fun `a template naming the label with spaces inside its braces is refused`() {
        val outcome: Outcome<ReviewPrompt> = ReviewPrompt.of(PromptId("content-review-1"), "{{word}} is {{ label }}")

        assertEquals(Outcome.Failure(ContentReviewFailure.PlaceholderNotInRow(" label ")), outcome)
    }

    @Test
    fun `a placeholder name no row field spells is refused, never sent as written`() {
        val outcome: Outcome<ReviewPrompt> =
            ReviewPrompt.of(PromptId("content-review-1"), "{{word}} means {{gloss-es}}")

        assertEquals(Outcome.Failure(ContentReviewFailure.PlaceholderNotInRow("gloss-es")), outcome)
    }

    @Test
    fun `a blank template is refused`() {
        val outcome: Outcome<ReviewPrompt> = ReviewPrompt.of(PromptId("content-review-1"), " \n")

        assertEquals(Outcome.Failure(ContentReviewFailure.TemplateBlank), outcome)
    }

    @Test
    fun `a template with no text beside its placeholders is refused, since a row may render it blank`() {
        val outcome: Outcome<ReviewPrompt> = ReviewPrompt.of(PromptId("content-review-1"), "{{definition}} {{glossEs}}")

        assertEquals(Outcome.Failure(ContentReviewFailure.TemplateBlank), outcome)
    }

    private fun promptOf(template: String): ReviewPrompt =
        when (val outcome: Outcome<ReviewPrompt> = ReviewPrompt.of(PromptId("content-review-1"), template)) {
            is Outcome.Success -> outcome.value
            is Outcome.Failure -> error("The template is refused: ${outcome.failure}")
        }
}
