package com.emm.mygame.ai.sentencefeedback.domain

import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.sentencefeedback.domain.SentenceFeedbackFailure.SentenceRefused

const val MOST_SENTENCE_CHARACTERS: Int = 200

@JvmInline
value class OwnSentence private constructor(val text: String) {
    companion object {
        fun of(text: String): Outcome<OwnSentence> {
            if (text.isBlank()) return Outcome.Failure(SentenceRefused.Blank)
            val characters: Int = text.codePointCount(0, text.length)
            val overMost = SentenceRefused.OverMostCharacters(characters = characters, most = MOST_SENTENCE_CHARACTERS)
            if (characters > MOST_SENTENCE_CHARACTERS) return Outcome.Failure(overMost)
            return Outcome.Success(OwnSentence(text))
        }
    }
}
