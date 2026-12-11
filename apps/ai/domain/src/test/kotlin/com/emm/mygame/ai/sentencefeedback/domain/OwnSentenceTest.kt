package com.emm.mygame.ai.sentencefeedback.domain

import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.sentencefeedback.domain.SentenceFeedbackFailure.SentenceRefused
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val OUTSIDE_THE_BASIC_PLANE: String = "😀"

class OwnSentenceTest {
    @Test
    fun `an own sentence keeps the text the player wrote`() {
        val checked: Outcome<OwnSentence> = OwnSentence.of(" I like coffee. ")

        assertEquals(" I like coffee. ", (checked as Outcome.Success).value.text)
    }

    @Test
    fun `an own sentence refuses a blank text`() {
        assertEquals(Outcome.Failure(SentenceRefused.Blank), OwnSentence.of(" \t\n"))
    }

    @Test
    fun `an own sentence refuses 201 characters, naming the count and the most`() {
        val refused = SentenceRefused.OverMostCharacters(characters = 201, most = 200)

        assertEquals(Outcome.Failure(refused), OwnSentence.of("a".repeat(201)))
    }

    @Test
    fun `an own sentence counts its characters as code points, as the api does`() {
        val checked: Outcome<OwnSentence> = OwnSentence.of(OUTSIDE_THE_BASIC_PLANE.repeat(200))

        assertEquals(400, (checked as Outcome.Success).value.text.length)
    }
}
