package com.emm.mygame.ai.sentencefeedback.domain

import com.emm.mygame.ai.run.domain.RunFailure

sealed interface SentenceFeedbackFailure : RunFailure.FeatureFailure {
    data object SentenceNotLast : SentenceFeedbackFailure

    data class LongestRequestPastMost(val most: Long, val bound: Long) : SentenceFeedbackFailure

    data object UsageUnstated : SentenceFeedbackFailure

    sealed interface SentenceRefused : SentenceFeedbackFailure {
        data object Blank : SentenceRefused

        data class OverMostCharacters(val characters: Int, val most: Int) : SentenceRefused

        data class RequestPastMost(val most: Long, val bound: Long) : SentenceRefused
    }
}
