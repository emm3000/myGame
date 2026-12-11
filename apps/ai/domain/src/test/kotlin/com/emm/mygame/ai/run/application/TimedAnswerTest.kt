package com.emm.mygame.ai.run.application

import com.emm.mygame.ai.run.domain.GPT_OSS_120B
import com.emm.mygame.ai.run.domain.ModelAnswer
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestEnd
import com.emm.mygame.ai.run.domain.RunFailure
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Duration

class TimedAnswerTest {
    @Test
    fun `an answer and an answer off the schema go on, and any other failure stops the run with it`() {
        val answered: Outcome<TimedReply> = Outcome.Success(TimedReply(RequestEnd.WithUsage(tokens = 500)))
        val offSchema = RunFailure.AnswerOffSchema(GPT_OSS_120B, RequestEnd.WithUsage(tokens = 80))
        val gone = RunFailure.ModelGone(GPT_OSS_120B)

        val steps: List<RunStep> = listOf(answered, Outcome.Failure(offSchema), Outcome.Failure(gone))
            .map { answer: Outcome<TimedReply> -> TimedAnswer(answer, Duration.ZERO).step }

        assertEquals(listOf(RunStep.Continue, RunStep.Continue, RunStep.Stop(gone)), steps)
    }
}

private data class TimedReply(override val usage: RequestEnd) : ModelAnswer
