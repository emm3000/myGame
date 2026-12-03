package com.emm.mygame.ai

import com.emm.mygame.ai.run.domain.BytesPerToken
import com.emm.mygame.ai.run.domain.Limit
import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.ModelCall
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptBytes
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.RunPlan
import com.emm.mygame.ai.run.domain.Vendor
import com.emm.mygame.ai.run.domain.WindowLimits
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate

class AiConfigurationTest {
    private val productionTable: LimitTable = AiConfiguration().limitTable()

    private val groqCandidate: ModelId = ModelId("openai/gpt-oss-120b")
    private val hydrogenJudge: ModelId = ModelId("gemini-4-hydrogen")

    private fun plan(judge: ModelId, judgeCap: RequestsAndTokens): RunPlan = RunPlan(
        candidateCalls = List(10) {
            ModelCall(model = groqCandidate, prompt = PromptBytes(1_000), maxOutputTokens = 500)
        },
        retryCount = 0,
        candidateCap = RequestsAndTokens(requests = 100, tokens = 100_000),
        judge = RunPlan.Judge(
            call = ModelCall(model = judge, prompt = PromptBytes(2_000), maxOutputTokens = 500),
            cap = judgeCap,
        ),
    )

    @Test
    fun `the production table holds exactly the candidate's and the judge's rows of A1`() {
        val a1Table: LimitTable = LimitTable(
            models = mapOf(
                ModelId("openai/gpt-oss-120b") to ModelLimits(
                    vendor = Vendor("Groq"),
                    readOn = LocalDate.of(2026, 12, 2),
                    perMinute = WindowLimits(requests = Limit.Of(30), tokens = Limit.Of(8_000)),
                    perDay = WindowLimits(requests = Limit.Of(1_000), tokens = Limit.Of(200_000)),
                    bytesPerToken = BytesPerToken.Unmeasured,
                ),
                ModelId("gemini-4-hydrogen") to ModelLimits(
                    vendor = Vendor("Google"),
                    readOn = LocalDate.of(2026, 12, 3),
                    perMinute = WindowLimits(requests = Limit.Of(5), tokens = Limit.Of(250_000)),
                    perDay = WindowLimits(requests = Limit.Of(20), tokens = Limit.None),
                    bytesPerToken = BytesPerToken.Unmeasured,
                ),
            ),
        )

        assertEquals(a1Table, productionTable)
    }

    @Test
    fun `a plan with the Groq candidate and the Hydrogen judge, each cap inside its day, is admitted`() {
        val outcome: Outcome<Map<ModelId, RequestsAndTokens>> =
            plan(hydrogenJudge, RequestsAndTokens(requests = 20, tokens = 50_000)).admit(productionTable)

        assertEquals(
            Outcome.Success(
                mapOf(
                    groqCandidate to RequestsAndTokens(requests = 10, tokens = 15_000),
                    hydrogenJudge to RequestsAndTokens(requests = 10, tokens = 25_000),
                ),
            ),
            outcome,
        )
    }

    @Test
    fun `a judge cap of 21 requests is refused for passing Hydrogen's 20 a day`() {
        val judgeCap: RequestsAndTokens = RequestsAndTokens(requests = 21, tokens = 50_000)

        val outcome: Outcome<Map<ModelId, RequestsAndTokens>> = plan(hydrogenJudge, judgeCap).admit(productionTable)

        assertEquals(
            Outcome.Failure(
                RunFailure.CapOverDayLimit(
                    model = hydrogenJudge,
                    cap = judgeCap,
                    perDay = WindowLimits(requests = Limit.Of(20), tokens = Limit.None),
                ),
            ),
            outcome,
        )
    }

    @Test
    fun `an alias the table lacks is refused as a model not in the table`() {
        val alias: ModelId = ModelId("gemini-flash-latest")

        val outcome: Outcome<Map<ModelId, RequestsAndTokens>> =
            plan(alias, RequestsAndTokens(requests = 20, tokens = 50_000)).admit(productionTable)

        assertEquals(Outcome.Failure(RunFailure.ModelNotInLimitTable(alias)), outcome)
    }

    @Test
    fun `a judge cap of any number of tokens passes Hydrogen's day, which states none`() {
        val outcome: Outcome<Map<ModelId, RequestsAndTokens>> =
            plan(hydrogenJudge, RequestsAndTokens(requests = 20, tokens = Long.MAX_VALUE)).admit(productionTable)

        assertEquals(
            Outcome.Success(
                mapOf(
                    groqCandidate to RequestsAndTokens(requests = 10, tokens = 15_000),
                    hydrogenJudge to RequestsAndTokens(requests = 10, tokens = 25_000),
                ),
            ),
            outcome,
        )
    }
}
