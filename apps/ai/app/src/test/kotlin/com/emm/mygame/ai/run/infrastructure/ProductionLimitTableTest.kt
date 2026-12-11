package com.emm.mygame.ai.run.infrastructure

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

class ProductionLimitTableTest {
    private val productionTable: LimitTable = productionLimitTable

    private val hydrogen: ModelId = ModelId("gemini-4-hydrogen")
    private val google: Vendor = Vendor("Google")

    private fun hydrogenAdmitted(most: RequestsAndTokens): Outcome<RunPlan.Admitted> =
        Outcome.Success(RunPlan.Admitted(modelLimits = productionTable.models.getValue(hydrogen), most = most))

    private fun plan(candidate: ModelId, cap: RequestsAndTokens): RunPlan = RunPlan(
        candidateCalls = List(10) {
            ModelCall(model = candidate, prompt = PromptBytes(2_000), maxOutputTokens = 500)
        },
        retryCount = 0,
        candidateCap = cap,
    )

    @Test
    fun `the production table holds exactly the Groq and the Hydrogen rows of A1`() {
        val a1Table: LimitTable = LimitTable(
            models = mapOf(
                ModelId("openai/gpt-oss-120b") to ModelLimits(
                    vendor = Vendor("Groq"),
                    perMinute = WindowLimits(requests = Limit.Of(30), tokens = Limit.Of(8_000)),
                    perDay = WindowLimits(requests = Limit.Of(1_000), tokens = Limit.Of(200_000)),
                    bytesPerToken = BytesPerToken.Measured(bytes = 2),
                ),
                ModelId("gemini-4-hydrogen") to ModelLimits(
                    vendor = Vendor("Google"),
                    perMinute = WindowLimits(requests = Limit.Of(5), tokens = Limit.Of(250_000)),
                    perDay = WindowLimits(requests = Limit.Of(20), tokens = Limit.None),
                    bytesPerToken = BytesPerToken.Unmeasured,
                ),
            ),
        )

        assertEquals(a1Table, productionTable)
    }

    @Test
    fun `the Groq row counts a 1 651-byte prompt and one output token as 827 tokens, 2 bytes a prompt token`() {
        val groq: ModelId = ModelId("openai/gpt-oss-120b")
        val call = ModelCall(model = groq, prompt = PromptBytes(1_651), maxOutputTokens = 1)

        val worstCase: RequestsAndTokens = productionTable.models.getValue(groq).worstCaseOf(call)

        assertEquals(RequestsAndTokens(requests = 1, tokens = 827), worstCase)
    }

    @Test
    fun `the Hydrogen row counts a 1 651-byte prompt and one output token as 1 652 tokens, one token a byte`() {
        val call = ModelCall(model = hydrogen, prompt = PromptBytes(1_651), maxOutputTokens = 1)

        val worstCase: RequestsAndTokens = productionTable.models.getValue(hydrogen).worstCaseOf(call)

        assertEquals(RequestsAndTokens(requests = 1, tokens = 1_652), worstCase)
    }

    @Test
    fun `a Hydrogen plan whose cap is inside its day is admitted`() {
        val outcome: Outcome<RunPlan.Admitted> =
            plan(hydrogen, RequestsAndTokens(requests = 20, tokens = 50_000)).admit(productionTable, google)

        assertEquals(hydrogenAdmitted(RequestsAndTokens(requests = 10, tokens = 25_000)), outcome)
    }

    @Test
    fun `a cap of 21 requests is refused for passing Hydrogen's 20 a day`() {
        val cap = RequestsAndTokens(requests = 21, tokens = 50_000)

        val outcome: Outcome<RunPlan.Admitted> = plan(hydrogen, cap).admit(productionTable, google)

        assertEquals(
            Outcome.Failure(
                RunFailure.CapOverDayLimit(
                    model = hydrogen,
                    cap = cap,
                    perDay = WindowLimits(requests = Limit.Of(20), tokens = Limit.None),
                ),
            ),
            outcome,
        )
    }

    @Test
    fun `an alias the table lacks is refused as a model not in the table`() {
        val alias: ModelId = ModelId("gemini-flash-latest")

        val outcome: Outcome<RunPlan.Admitted> =
            plan(alias, RequestsAndTokens(requests = 20, tokens = 50_000)).admit(productionTable, google)

        assertEquals(Outcome.Failure(RunFailure.ModelNotInLimitTable(alias)), outcome)
    }

    @Test
    fun `a cap of any number of tokens passes Hydrogen's day, which states none`() {
        val outcome: Outcome<RunPlan.Admitted> =
            plan(hydrogen, RequestsAndTokens(requests = 20, tokens = Long.MAX_VALUE)).admit(productionTable, google)

        assertEquals(hydrogenAdmitted(RequestsAndTokens(requests = 10, tokens = 25_000)), outcome)
    }
}
