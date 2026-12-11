package com.emm.mygame.ai.sentencefeedback.application

import com.emm.mygame.ai.run.domain.GPT_OSS_120B
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.groqFreePlanRow
import com.emm.mygame.ai.sentencefeedback.domain.SentenceFeedback
import com.emm.mygame.ai.sentencefeedback.domain.answered
import com.emm.mygame.ai.sentencefeedback.domain.feedbackCandidate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AnswerSentenceTest {
    @Test
    fun `sends the sentence inside the candidate's prompt`() {
        val model = ScriptedFeedbackModel(listOf(answered(SentenceFeedback.Natural)))

        AnswerSentence(model).execute(feedbackCandidate(), "I like coffee.", groqFreePlanRow())

        assertEquals(listOf("Check the sentence.\nSentence:\nI like coffee.\n"), model.prompts)
    }

    @Test
    fun `a correction that reads as its sentence leaves as natural with no correction`() {
        val sameWords: SentenceFeedback = SentenceFeedback.Corrected("i study english on monday .")
        val model = ScriptedFeedbackModel(listOf(answered(sameWords)))

        val answer = AnswerSentence(model).execute(feedbackCandidate(), "I study English on Monday.", groqFreePlanRow())

        assertEquals(answered(SentenceFeedback.Natural), answer)
    }

    @Test
    fun `a correction that changes a word leaves as the model wrote it`() {
        val oneWord: SentenceFeedback = SentenceFeedback.Corrected("I need two tickets.")
        val model = ScriptedFeedbackModel(listOf(answered(oneWord)))

        val answer = AnswerSentence(model).execute(feedbackCandidate(), "I need two ticket.", groqFreePlanRow())

        assertEquals(answered(oneWord), answer)
    }

    @Test
    fun `a failure of the model leaves as it came`() {
        val unreachable: Outcome.Failure = Outcome.Failure(RunFailure.ModelUnreachable(GPT_OSS_120B))
        val model = ScriptedFeedbackModel(listOf(unreachable))

        val answer = AnswerSentence(model).execute(feedbackCandidate(), "I like coffee.", groqFreePlanRow())

        assertEquals(unreachable, answer)
    }
}
