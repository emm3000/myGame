package com.emm.mygame.ai.run.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class RunPlanTest {
    private val limits: LimitTable = groqLimitTable()

    @Test
    fun `the sum counts the candidate's call on each example and the judge's on each answer, per model`() {
        val unretriedRun: RunPlan = candidateRun(exampleCount = 10, retryCount = 0)

        val most: Map<ModelId, RequestsAndTokens> = mapOf(
            GPT_OSS_120B to RequestsAndTokens(requests = 10, tokens = 30_000),
            GPT_OSS_20B to RequestsAndTokens(requests = 10, tokens = 15_000),
        )
        assertEquals(Outcome.Success(most), unretriedRun.admit(limits))
    }

    @Test
    fun `each call counts once and once more for each retry`() {
        val onceRetriedRun: RunPlan = candidateRun(exampleCount = 10, retryCount = 1)

        val most: Map<ModelId, RequestsAndTokens> = mapOf(
            GPT_OSS_120B to RequestsAndTokens(requests = 20, tokens = 60_000),
            GPT_OSS_20B to RequestsAndTokens(requests = 20, tokens = 30_000),
        )
        assertEquals(Outcome.Success(most), onceRetriedRun.admit(limits))
    }

    @Test
    fun `the candidate's sum counts each example's own prompt and the output cap, once and once more for each retry`() {
        val twiceRetriedRun: RunPlan =
            mixedPromptRun(candidateCap = RequestsAndTokens(requests = 1_000, tokens = 200_000))

        val most: Map<ModelId, RequestsAndTokens> = mapOf(
            GPT_OSS_120B to RequestsAndTokens(requests = 9, tokens = 27_000),
            GPT_OSS_20B to RequestsAndTokens(requests = 9, tokens = 13_500),
        )
        assertEquals(Outcome.Success(most), twiceRetriedRun.admit(limits))
    }

    @Test
    fun `a sum of mixed prompts that equals its cap in requests and in tokens is admitted`() {
        val capOfItsSum = RequestsAndTokens(requests = 9, tokens = 27_000)

        val most: Map<ModelId, RequestsAndTokens> = mapOf(
            GPT_OSS_120B to capOfItsSum,
            GPT_OSS_20B to RequestsAndTokens(requests = 9, tokens = 13_500),
        )
        assertEquals(Outcome.Success(most), mixedPromptRun(candidateCap = capOfItsSum).admit(limits))
    }

    @Test
    fun `a sum of mixed prompts one token over its cap is refused`() {
        val oneTokenShortCap = RequestsAndTokens(requests = 9, tokens = 26_999)

        val overCap = RunFailure.OverCap(
            model = GPT_OSS_120B,
            most = RequestsAndTokens(requests = 9, tokens = 27_000),
            cap = oneTokenShortCap,
        )
        assertEquals(Outcome.Failure(overCap), mixedPromptRun(candidateCap = oneTokenShortCap).admit(limits))
    }

    @Test
    fun `a sum of mixed prompts one request over its cap is refused`() {
        val oneRequestShortCap = RequestsAndTokens(requests = 8, tokens = 27_000)

        val overCap = RunFailure.OverCap(
            model = GPT_OSS_120B,
            most = RequestsAndTokens(requests = 9, tokens = 27_000),
            cap = oneRequestShortCap,
        )
        assertEquals(Outcome.Failure(overCap), mixedPromptRun(candidateCap = oneRequestShortCap).admit(limits))
    }

    @Test
    fun `a plan with no judge admits the candidate alone and answers no judge's entry`() {
        val unjudgedRun: RunPlan = candidateRun(exampleCount = 10, retryCount = 0).copy(judge = null)

        val most: Map<ModelId, RequestsAndTokens> =
            mapOf(GPT_OSS_120B to RequestsAndTokens(requests = 10, tokens = 30_000))
        assertEquals(Outcome.Success(most), unjudgedRun.admit(limits))
    }

    @Test
    fun `a judge whose row is unread is refused as a model absent from the limit table`() {
        val unreadJudgeRun: RunPlan = candidateRun(exampleCount = 10, retryCount = 0)
            .copy(judge = judgeOf(call(model = GEMINI_4_HYDROGEN, promptBytes = 1_000, maxOutputTokens = 500)))

        assertEquals(
            Outcome.Failure(RunFailure.ModelNotInLimitTable(GEMINI_4_HYDROGEN)),
            unreadJudgeRun.admit(limits),
        )
    }

    @Test
    fun `66 examples of 2 000 prompt tokens and a 1 000 output cap fit a cap of 200 000 tokens`() {
        val sixtySixExamplesRun: RunPlan = candidateRun(exampleCount = 66, retryCount = 0)

        assertInstanceOf(Outcome.Success::class.java, sixtySixExamplesRun.admit(limits))
    }

    @Test
    fun `67 examples of 2 000 prompt tokens and a 1 000 output cap pass a cap of 200 000 tokens and are refused`() {
        val sixtySevenExamplesRun: RunPlan = candidateRun(exampleCount = 67, retryCount = 0)

        val overCap = RunFailure.OverCap(
            model = GPT_OSS_120B,
            most = RequestsAndTokens(requests = 67, tokens = 201_000),
            cap = RequestsAndTokens(requests = 1_000, tokens = 200_000),
        )
        assertEquals(Outcome.Failure(overCap), sixtySevenExamplesRun.admit(limits))
    }

    @Test
    fun `a sum that equals its cap in requests and in tokens is admitted`() {
        val capOfItsSum = RequestsAndTokens(requests = 66, tokens = 198_000)
        val runCappedAtItsSum: RunPlan = candidateRun(exampleCount = 66, retryCount = 0)
            .copy(candidateCap = capOfItsSum)

        val most: Map<ModelId, RequestsAndTokens> = mapOf(
            GPT_OSS_120B to capOfItsSum,
            GPT_OSS_20B to RequestsAndTokens(requests = 66, tokens = 99_000),
        )
        assertEquals(Outcome.Success(most), runCappedAtItsSum.admit(limits))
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
        assertEquals(Outcome.Failure(overDay), overDayRun.admit(limits))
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
        assertEquals(Outcome.Failure(overDay), overDayRun.admit(limits))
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
        assertEquals(Outcome.Failure(overCap), elevenExamplesRun.admit(limits))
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
        assertEquals(Outcome.Failure(overMinute), minuteAndOneTokenRun.admit(limits))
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
        assertEquals(Outcome.Failure(overMinute), lastExampleOverMinuteRun.admit(limits))
    }

    @Test
    fun `a day's tokens the vendor does not state are none, never zero, so a cap above any stated day is admitted`() {
        val underMillionRun: RunPlan = unstatedDayRun(exampleCount = 333)

        assertInstanceOf(Outcome.Success::class.java, underMillionRun.admit(unstatedDayLimits()))
    }

    @Test
    fun `a day's tokens the vendor does not state leave the cap alone to bound them`() {
        val overMillionRun: RunPlan = unstatedDayRun(exampleCount = 334)

        val overCap = RunFailure.OverCap(
            model = GPT_OSS_120B,
            most = RequestsAndTokens(requests = 334, tokens = 1_002_000),
            cap = RequestsAndTokens(requests = 1_000, tokens = 1_000_000),
        )
        assertEquals(Outcome.Failure(overCap), overMillionRun.admit(unstatedDayLimits()))
    }

    @Test
    fun `a sum past the largest count of tokens is refused, never wrapped`() {
        val overflowingRun = RunPlan(
            candidateCalls = List(4) { call(model = GPT_OSS_120B, promptBytes = Int.MAX_VALUE, maxOutputTokens = 1) },
            retryCount = Int.MAX_VALUE - 1,
            candidateCap = RequestsAndTokens(requests = Long.MAX_VALUE, tokens = Long.MAX_VALUE),
            judge = null,
        )

        assertEquals(Outcome.Failure(RunFailure.CountOverflows), overflowingRun.admit(unlimitedLimits()))
    }

    @Test
    fun `a judge's sum past the largest count of tokens is refused, never wrapped`() {
        val unboundedCap = RequestsAndTokens(requests = Long.MAX_VALUE, tokens = Long.MAX_VALUE)
        val overflowingJudgeRun = RunPlan(
            candidateCalls = List(4) { call(model = GPT_OSS_120B, promptBytes = 2_000, maxOutputTokens = 1_000) },
            retryCount = Int.MAX_VALUE - 1,
            candidateCap = unboundedCap,
            judge = RunPlan.Judge(
                call = call(model = GPT_OSS_20B, promptBytes = Int.MAX_VALUE, maxOutputTokens = 1),
                cap = unboundedCap,
            ),
        )

        assertEquals(Outcome.Failure(RunFailure.CountOverflows), overflowingJudgeRun.admit(unlimitedLimits()))
    }

    @Test
    fun `a run whose judge is its candidate's model is refused`() {
        val selfJudgedRun: RunPlan = candidateRun(exampleCount = 1, retryCount = 0)
            .copy(judge = judgeOf(call(model = GPT_OSS_120B, promptBytes = 1_000, maxOutputTokens = 500)))

        assertEquals(Outcome.Failure(RunFailure.JudgeIsCandidate(GPT_OSS_120B)), selfJudgedRun.admit(limits))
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

    private fun unstatedDayLimits(): LimitTable {
        val unstatedDayRow: ModelLimits = groqFreePlanRow()
            .copy(perDay = WindowLimits(requests = Limit.Of(1_000), tokens = Limit.None))
        return LimitTable(models = mapOf(GPT_OSS_120B to unstatedDayRow, GPT_OSS_20B to groqFreePlanRow()))
    }

    private fun unstatedDayRun(exampleCount: Int): RunPlan = candidateRun(exampleCount = exampleCount, retryCount = 0)
        .copy(
            candidateCap = RequestsAndTokens(requests = 1_000, tokens = 1_000_000),
            judge = judgeOf(call(model = GPT_OSS_20B, promptBytes = 100, maxOutputTokens = 100)),
        )

    private fun mixedPromptRun(candidateCap: RequestsAndTokens): RunPlan = RunPlan(
        candidateCalls = calls(
            model = GPT_OSS_120B,
            promptBytes = listOf(1_000, 2_000, 3_000),
            maxOutputTokens = 1_000,
        ),
        retryCount = 2,
        candidateCap = candidateCap,
        judge = judgeOf(call(model = GPT_OSS_20B, promptBytes = 1_000, maxOutputTokens = 500)),
    )

    private fun unlimitedLimits(): LimitTable {
        val unlimited = WindowLimits(requests = Limit.None, tokens = Limit.None)
        val unlimitedRow: ModelLimits = groqFreePlanRow().copy(perMinute = unlimited, perDay = unlimited)
        return LimitTable(models = mapOf(GPT_OSS_120B to unlimitedRow, GPT_OSS_20B to unlimitedRow))
    }

    private fun judgeOf(call: ModelCall): RunPlan.Judge =
        RunPlan.Judge(call = call, cap = RequestsAndTokens(requests = 1_000, tokens = 200_000))

    private fun candidateRun(exampleCount: Int, retryCount: Int): RunPlan = RunPlan(
        candidateCalls = List(exampleCount) {
            call(model = GPT_OSS_120B, promptBytes = 2_000, maxOutputTokens = 1_000)
        },
        retryCount = retryCount,
        candidateCap = RequestsAndTokens(requests = 1_000, tokens = 200_000),
        judge = judgeOf(call(model = GPT_OSS_20B, promptBytes = 1_000, maxOutputTokens = 500)),
    )
}
