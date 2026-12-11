package com.emm.mygame.ai.drafting.domain

import com.emm.mygame.ai.run.domain.GPT_OSS_120B
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelParameters
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.domain.ReasoningEffort
import com.emm.mygame.ai.run.domain.parametersOfFourThousandTokensARequest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class EarlierJudgeRecordTest {
    private val run: JudgeIdentity =
        JudgeIdentity(PromptId("content-review-1"), GPT_OSS_120B, parametersOfFourThousandTokensARequest())
    private val answers: List<JudgedBefore> = listOf(JudgedBefore(FrameKey(WordId("give"), "Give it back."), "gap_fit"))

    @Test
    fun `a record of the run's prompt, model and parameters holds its answers as earlier verdicts`() {
        assertEquals(answers, EarlierJudgeRecord(run, answers).earlierVerdictsFor(run))
    }

    @Test
    fun `a record whose prompt, model or any parameter differs from the run's holds no earlier verdict`() {
        val parameters: ModelParameters = run.parameters
        val others: List<JudgeIdentity> = listOf(
            run.copy(prompt = PromptId("content-review-2")),
            run.copy(judge = ModelId("openai/gpt-oss-20b")),
            run.copy(parameters = parameters.copy(maxCompletionTokens = parameters.maxCompletionTokens + 1)),
            run.copy(parameters = parameters.copy(reasoningEffort = ReasoningEffort.High)),
            run.copy(parameters = parameters.copy(seed = parameters.seed + 1)),
            run.copy(parameters = parameters.copy(temperature = parameters.temperature + 0.5)),
            run.copy(parameters = parameters.copy(topP = parameters.topP / 2)),
        )

        val verdicts: List<List<JudgedBefore>> =
            others.map { other: JudgeIdentity -> EarlierJudgeRecord(other, answers).earlierVerdictsFor(run) }

        assertEquals(List(others.size) { emptyList<JudgedBefore>() }, verdicts)
    }
}
