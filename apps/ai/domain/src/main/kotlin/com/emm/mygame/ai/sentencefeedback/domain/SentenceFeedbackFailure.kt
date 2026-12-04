package com.emm.mygame.ai.sentencefeedback.domain

import com.emm.mygame.ai.run.domain.RunFailure

sealed interface SentenceFeedbackFailure : RunFailure.FeatureFailure {
    data object SentenceNotLast : SentenceFeedbackFailure
}
