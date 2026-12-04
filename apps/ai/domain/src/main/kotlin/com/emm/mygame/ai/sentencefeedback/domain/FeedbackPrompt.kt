package com.emm.mygame.ai.sentencefeedback.domain

import com.emm.mygame.ai.contentreview.domain.PromptId
import com.emm.mygame.ai.run.domain.Outcome

private const val SENTENCE_PLACEHOLDER: String = "{{sentence}}"

class FeedbackPrompt private constructor(val id: PromptId, val template: String) {
    fun render(sentence: String): String = template.replace(SENTENCE_PLACEHOLDER, sentence)

    companion object {
        fun of(id: PromptId, template: String): Outcome<FeedbackPrompt> {
            val placeholderAt: Int = template.indexOf(SENTENCE_PLACEHOLDER)
            val isSentenceLast: Boolean = placeholderAt >= 0 &&
                template.substring(placeholderAt + SENTENCE_PLACEHOLDER.length).isBlank()
            val isSentenceOnce: Boolean = placeholderAt == template.lastIndexOf(SENTENCE_PLACEHOLDER)
            if (!isSentenceLast || !isSentenceOnce) return Outcome.Failure(SentenceFeedbackFailure.SentenceNotLast)
            return Outcome.Success(FeedbackPrompt(id, template))
        }
    }
}
