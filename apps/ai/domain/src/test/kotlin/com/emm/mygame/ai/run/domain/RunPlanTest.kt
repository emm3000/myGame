package com.emm.mygame.ai.run.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class RunPlanTest {
    private val limits: LimitTable = groqLimitTable()

    @Test
    fun `the sum counts the candidate's call on each example`() {
        val unretriedRun: RunPlan = candidateRun(exampleCount = 10, retryCount = 0)

        val most = RequestsAndTokens(requests = 10, tokens = 30_000)
        assertEquals(admittedWith(most), unretriedRun.admit(limits, GROQ))
    }

    @Test
    fun `each call counts once and once more for each retry`() {
        val onceRetriedRun: RunPlan = candidateRun(exampleCount = 10, retryCount = 1)

        val most = RequestsAndTokens(requests = 20, tokens = 60_000)
        assertEquals(admittedWith(most), onceRetriedRun.admit(limits, GROQ))
    }

    @Test
    fun `the candidate's sum counts each example's own prompt and the output cap, once and once more for each retry`() {
        val twiceRetriedRun: RunPlan =
            mixedPromptRun(candidateCap = RequestsAndTokens(requests = 1_000, tokens = 200_000))

        val most = RequestsAndTokens(requests = 9, tokens = 27_000)
        assertEquals(admittedWith(most), twiceRetriedRun.admit(limits, GROQ))
    }

    @Test
    fun `a sum of mixed prompts that equals its cap in requests and in tokens is admitted`() {
        val capOfItsSum = RequestsAndTokens(requests = 9, tokens = 27_000)

        assertEquals(admittedWith(capOfItsSum), mixedPromptRun(candidateCap = capOfItsSum).admit(limits, GROQ))
    }

    @Test
    fun `a sum of mixed prompts one token over its cap is refused`() {
        val oneTokenShortCap = RequestsAndTokens(requests = 9, tokens = 26_999)

        val overCap = RunFailure.OverCap(
            model = GPT_OSS_120B,
            most = RequestsAndTokens(requests = 9, tokens = 27_000),
            cap = oneTokenShortCap,
        )
        assertEquals(Outcome.Failure(overCap), mixedPromptRun(candidateCap = oneTokenShortCap).admit(limits, GROQ))
    }

    @Test
    fun `a sum of mixed prompts one request over its cap is refused`() {
        val oneRequestShortCap = RequestsAndTokens(requests = 8, tokens = 27_000)

        val overCap = RunFailure.OverCap(
            model = GPT_OSS_120B,
            most = RequestsAndTokens(requests = 9, tokens = 27_000),
            cap = oneRequestShortCap,
        )
        assertEquals(Outcome.Failure(overCap), mixedPromptRun(candidateCap = oneRequestShortCap).admit(limits, GROQ))
    }

    @Test
    fun `66 examples of 2 000 prompt tokens and a 1 000 output cap fit a cap of 200 000 tokens`() {
        val sixtySixExamplesRun: RunPlan = candidateRun(exampleCount = 66, retryCount = 0)

        assertInstanceOf(Outcome.Success::class.java, sixtySixExamplesRun.admit(limits, GROQ))
    }

    @Test
    fun `67 examples of 2 000 prompt tokens and a 1 000 output cap pass a cap of 200 000 tokens and are refused`() {
        val sixtySevenExamplesRun: RunPlan = candidateRun(exampleCount = 67, retryCount = 0)

        val overCap = RunFailure.OverCap(
            model = GPT_OSS_120B,
            most = RequestsAndTokens(requests = 67, tokens = 201_000),
            cap = RequestsAndTokens(requests = 1_000, tokens = 200_000),
        )
        assertEquals(Outcome.Failure(overCap), sixtySevenExamplesRun.admit(limits, GROQ))
    }

    @Test
    fun `a sum that equals its cap in requests and in tokens is admitted`() {
        val capOfItsSum = RequestsAndTokens(requests = 66, tokens = 198_000)
        val runCappedAtItsSum: RunPlan = candidateRun(exampleCount = 66, retryCount = 0)
            .copy(candidateCap = capOfItsSum)

        assertEquals(admittedWith(capOfItsSum), runCappedAtItsSum.admit(limits, GROQ))
    }

    @Test
    fun `a cap over the model's limit for a day is refused`() {
        val dayAndOneTokenCap = RequestsAndTokens(requests = 1_000, tokens = 200_001)
        val overDayRun: RunPlan = candidateRun(exampleCount = 1, retryCount = 0)
            .copy(candidateCap = dayAndOneTokenCap)

        val overDay = RunFailure.CapOverDayLimit(
            model = GPT_OSS_120B,
            cap = dayAndOneTokenCap,
            perDay = groqFreePlanRow().perDay,
        )
        assertEquals(Outcome.Failure(overDay), overDayRun.admit(limits, GROQ))
    }

    @Test
    fun `a cap of requests over the model's requests a day is refused`() {
        val dayAndOneRequestCap = RequestsAndTokens(requests = 1_001, tokens = 200_000)
        val overDayRun: RunPlan = candidateRun(exampleCount = 1, retryCount = 0)
            .copy(candidateCap = dayAndOneRequestCap)

        val overDay = RunFailure.CapOverDayLimit(
            model = GPT_OSS_120B,
            cap = dayAndOneRequestCap,
            perDay = groqFreePlanRow().perDay,
        )
        assertEquals(Outcome.Failure(overDay), overDayRun.admit(limits, GROQ))
    }

    @Test
    fun `a sum of requests over the cap's requests is refused`() {
        val tenRequestCap = RequestsAndTokens(requests = 10, tokens = 200_000)
        val elevenExamplesRun: RunPlan = candidateRun(exampleCount = 11, retryCount = 0)
            .copy(candidateCap = tenRequestCap)

        val overCap = RunFailure.OverCap(
            model = GPT_OSS_120B,
            most = RequestsAndTokens(requests = 11, tokens = 33_000),
            cap = tenRequestCap,
        )
        assertEquals(Outcome.Failure(overCap), elevenExamplesRun.admit(limits, GROQ))
    }

    @Test
    fun `one request at its most over the model's tokens a minute is refused, since it could never be sent`() {
        val minuteAndOneTokenRun: RunPlan = candidateRun(exampleCount = 1, retryCount = 0)
            .copy(candidateCalls = listOf(call(model = GPT_OSS_120B, promptBytes = 7_001, maxOutputTokens = 1_000)))

        val overMinute = RunFailure.RequestOverMinuteLimit(
            model = GPT_OSS_120B,
            request = RequestsAndTokens(requests = 1, tokens = 8_001),
            perMinute = groqFreePlanRow().perMinute,
        )
        assertEquals(Outcome.Failure(overMinute), minuteAndOneTokenRun.admit(limits, GROQ))
    }

    @Test
    fun `the minute check reads the largest request, so a last example alone over the model's minute is refused`() {
        val lastExampleOverMinuteRun: RunPlan = candidateRun(exampleCount = 1, retryCount = 0).copy(
            candidateCalls = calls(
                model = GPT_OSS_120B,
                promptBytes = listOf(1_000, 1_000, 7_001),
                maxOutputTokens = 1_000,
            ),
        )

        val overMinute = RunFailure.RequestOverMinuteLimit(
            model = GPT_OSS_120B,
            request = RequestsAndTokens(requests = 1, tokens = 8_001),
            perMinute = groqFreePlanRow().perMinute,
        )
        assertEquals(Outcome.Failure(overMinute), lastExampleOverMinuteRun.admit(limits, GROQ))
    }

    @Test
    fun `admit answers the model's limit row with the run's worst case`() {
        val onceRetriedRun: RunPlan = unstatedDayRun(exampleCount = 2).copy(retryCount = 1)

        val unstatedDayRow: ModelLimits = unstatedDayLimits().models.getValue(GPT_OSS_120B)
        val most = RequestsAndTokens(requests = 4, tokens = 12_000)
        assertEquals(
            Outcome.Success(RunPlan.Admitted(modelLimits = unstatedDayRow, most = most)),
            onceRetriedRun.admit(unstatedDayLimits(), GROQ),
        )
    }

    @Test
    fun `a day's tokens the vendor does not state are none, never zero, so a cap above any stated day is admitted`() {
        val underMillionRun: RunPlan = unstatedDayRun(exampleCount = 333)

        assertInstanceOf(Outcome.Success::class.java, underMillionRun.admit(unstatedDayLimits(), GROQ))
    }

    @Test
    fun `a day's tokens the vendor does not state leave the cap alone to bound them`() {
        val overMillionRun: RunPlan = unstatedDayRun(exampleCount = 334)

        val overCap = RunFailure.OverCap(
            model = GPT_OSS_120B,
            most = RequestsAndTokens(requests = 334, tokens = 1_002_000),
            cap = RequestsAndTokens(requests = 1_000, tokens = 1_000_000),
        )
        assertEquals(Outcome.Failure(overCap), overMillionRun.admit(unstatedDayLimits(), GROQ))
    }

    @Test
    fun `a plan reads at least one example`() {
        assertThrows(IllegalArgumentException::class.java) {
            candidateRun(exampleCount = 1, retryCount = 0).copy(candidateCalls = emptyList())
        }
    }

    @Test
    fun `a plan's candidate calls name one model`() {
        val twoModelCalls: List<ModelCall> = listOf(
            call(model = GPT_OSS_120B, promptBytes = 2_000, maxOutputTokens = 1_000),
            call(model = GPT_OSS_20B, promptBytes = 2_000, maxOutputTokens = 1_000),
        )

        assertThrows(IllegalArgumentException::class.java) {
            candidateRun(exampleCount = 1, retryCount = 0).copy(candidateCalls = twoModelCalls)
        }
    }

    private fun admittedWith(most: RequestsAndTokens): Outcome<RunPlan.Admitted> =
        Outcome.Success(RunPlan.Admitted(modelLimits = groqFreePlanRow(), most = most))

    private fun unstatedDayLimits(): LimitTable {
        val unstatedDayRow: ModelLimits = groqFreePlanRow()
            .copy(perDay = WindowLimits(requests = Limit.Of(1_000), tokens = Limit.None))
        return LimitTable(models = mapOf(GPT_OSS_120B to unstatedDayRow, GPT_OSS_20B to groqFreePlanRow()))
    }

    private fun unstatedDayRun(exampleCount: Int): RunPlan = candidateRun(exampleCount = exampleCount, retryCount = 0)
        .copy(candidateCap = RequestsAndTokens(requests = 1_000, tokens = 1_000_000))

    private fun mixedPromptRun(candidateCap: RequestsAndTokens): RunPlan = RunPlan(
        candidateCalls = calls(
            model = GPT_OSS_120B,
            promptBytes = listOf(1_000, 2_000, 3_000),
            maxOutputTokens = 1_000,
        ),
        retryCount = 2,
        candidateCap = candidateCap,
    )

    private fun candidateRun(exampleCount: Int, retryCount: Int): RunPlan = RunPlan(
        candidateCalls = List(exampleCount) {
            call(model = GPT_OSS_120B, promptBytes = 2_000, maxOutputTokens = 1_000)
        },
        retryCount = retryCount,
        candidateCap = RequestsAndTokens(requests = 1_000, tokens = 200_000),
    )
}
