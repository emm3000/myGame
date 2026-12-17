package com.emm.mygame.feature.lessons.words.aloud

import com.emm.mygame.core.model.learning.OWN_SENTENCE_MAX_LENGTH
import com.emm.mygame.core.model.learning.SentenceFeedbackResult
import kotlin.time.Instant

data class OwnSentence(val text: String, val check: Check) {

    val isTooLong: Boolean
        get() = text.codePointCount(0, text.length) > OWN_SENTENCE_MAX_LENGTH

    sealed interface Check {

        data object Unasked : Check

        data object Sending : Check

        data class Answered(val result: SentenceFeedbackResult, val answeredAt: Instant?) : Check
    }

    companion object {
        val empty: OwnSentence = OwnSentence(text = "", check = Check.Unasked)
    }
}
