package com.emm.mygame.ai.sentencefeedback.domain

import com.emm.mygame.ai.contentreview.domain.ExampleId
import com.emm.mygame.ai.run.domain.RunFailure

sealed interface SentenceFeedbackFailure : RunFailure.FeatureFailure {
    data object SentenceNotLast : SentenceFeedbackFailure

    data class EntryNotInDataset(val example: ExampleId) : SentenceFeedbackFailure
}
