package com.emm.mygame.ai.sentencefeedback.domain

sealed interface SentenceFeedback {
    data object Natural : SentenceFeedback

    data class Corrected(val correction: String) : SentenceFeedback {
        init {
            require(correction.isNotBlank()) { "A correction is never blank" }
        }
    }

    data object Unclear : SentenceFeedback
}
