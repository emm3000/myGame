package com.emm.mygame.ai.sentencefeedback.domain

import com.emm.mygame.ai.contentreview.domain.PromptId
import com.emm.mygame.ai.run.domain.Outcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class FeedbackPromptTest {
    @Test
    fun `renders the sentence in place of its placeholder at the end`() {
        assertEquals("Check the sentence.\nSentence:\nI like coffee.\n", feedbackPrompt().render("I like coffee."))
    }

    @Test
    fun `refuses a template whose sentence is followed by more text`() {
        val sentenceFirst: String = "Sentence:\n{{sentence}}\nAnswer with JSON."

        assertEquals(sentenceNotLast(), FeedbackPrompt.of(PromptId("sentence-feedback-1"), sentenceFirst))
    }

    @Test
    fun `refuses a template without the sentence`() {
        assertEquals(sentenceNotLast(), FeedbackPrompt.of(PromptId("sentence-feedback-1"), "Check nothing."))
    }

    @Test
    fun `refuses a template that holds the sentence twice`() {
        val twice: String = "{{sentence}}\nSentence:\n{{sentence}}"

        assertEquals(sentenceNotLast(), FeedbackPrompt.of(PromptId("sentence-feedback-1"), twice))
    }
}

private fun sentenceNotLast(): Outcome<FeedbackPrompt> = Outcome.Failure(SentenceFeedbackFailure.SentenceNotLast)
