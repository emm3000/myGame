package com.emm.mygame.ai.sentencefeedback.application

import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.Vendor
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackCandidate
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackModel
import com.emm.mygame.ai.sentencefeedback.domain.ModelFeedback
import com.emm.mygame.ai.sentencefeedback.domain.SentenceFeedback
import com.emm.mygame.ai.sentencefeedback.domain.SentenceReading

class AnswerSentence(private val model: FeedbackModel) {
    val vendor: Vendor
        get() = model.vendor

    fun execute(candidate: FeedbackCandidate, sentence: String, limits: ModelLimits): Outcome<ModelFeedback> =
        when (val answer: Outcome<ModelFeedback> = model.feedbackOn(candidate.requestOn(sentence), limits)) {
            is Outcome.Failure -> answer
            is Outcome.Success -> Outcome.Success(answer.value.readAgainst(sentence))
        }
}

private fun ModelFeedback.readAgainst(sentence: String): ModelFeedback {
    val correction: SentenceFeedback.Corrected = feedback as? SentenceFeedback.Corrected ?: return this
    val readsAsSentence: Boolean = SentenceReading.of(correction.correction) == SentenceReading.of(sentence)
    return if (readsAsSentence) copy(feedback = SentenceFeedback.Natural) else this
}
