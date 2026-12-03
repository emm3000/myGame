package com.emm.mygame.ai.run.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class StatedLimitsTest {
    private val groqRow: ModelLimits = groqFreePlanRow()
    private val responseUsage: RequestEnd = RequestEnd.WithUsage(tokens = 1_026)

    private fun staleAgainstGroqRow(stated: StatedLimits): Outcome<Unit> = Outcome.Failure(
        RunFailure.StaleLimits(
            model = GPT_OSS_120B,
            tableRequestsPerDay = Limit.Of(1_000),
            statedRequestsPerDay = stated.requestsPerDay,
            tableTokensPerMinute = Limit.Of(8_000),
            statedTokensPerMinute = stated.tokensPerMinute,
            usage = responseUsage,
        ),
    )

    @Test
    fun `limits stated as the row's requests a day and tokens a minute confirm the row`() {
        val stated = StatedLimits(requestsPerDay = 1_000, tokensPerMinute = 8_000)

        assertEquals(Outcome.Success(Unit), groqRow.checkStated(GPT_OSS_120B, stated, responseUsage))
    }

    @Test
    fun `another number of requests a day than the row's answers stale limits naming both numbers and the usage`() {
        val developerPlanDay = StatedLimits(requestsPerDay = 500_000, tokensPerMinute = 8_000)

        assertEquals(
            staleAgainstGroqRow(developerPlanDay),
            groqRow.checkStated(GPT_OSS_120B, developerPlanDay, responseUsage),
        )
    }

    @Test
    fun `another number of tokens a minute than the row's answers stale limits naming both numbers and the usage`() {
        val developerPlanMinute = StatedLimits(requestsPerDay = 1_000, tokensPerMinute = 250_000)

        assertEquals(
            staleAgainstGroqRow(developerPlanMinute),
            groqRow.checkStated(GPT_OSS_120B, developerPlanMinute, responseUsage),
        )
    }

    @Test
    fun `a stated number against a row that states none answers stale limits`() {
        val rowWithNoDayRequests: ModelLimits =
            groqRow.copy(perDay = WindowLimits(requests = Limit.None, tokens = Limit.Of(200_000)))
        val stated = StatedLimits(requestsPerDay = 1_000, tokensPerMinute = 8_000)

        val expected = RunFailure.StaleLimits(
            model = GPT_OSS_120B,
            tableRequestsPerDay = Limit.None,
            statedRequestsPerDay = 1_000,
            tableTokensPerMinute = Limit.Of(8_000),
            statedTokensPerMinute = 8_000,
            usage = responseUsage,
        )
        assertEquals(Outcome.Failure(expected), rowWithNoDayRequests.checkStated(GPT_OSS_120B, stated, responseUsage))
    }

    @Test
    fun `requests a day stated alone as the row's confirm the row`() {
        val requestsAlone = StatedLimits(requestsPerDay = 1_000, tokensPerMinute = null)

        assertEquals(Outcome.Success(Unit), groqRow.checkStated(GPT_OSS_120B, requestsAlone, responseUsage))
    }

    @Test
    fun `requests a day stated alone, other than the row's, answer stale limits`() {
        val developerPlanDayAlone = StatedLimits(requestsPerDay = 500_000, tokensPerMinute = null)

        assertEquals(
            staleAgainstGroqRow(developerPlanDayAlone),
            groqRow.checkStated(GPT_OSS_120B, developerPlanDayAlone, responseUsage),
        )
    }

    @Test
    fun `tokens a minute stated alone, other than the row's, answer stale limits`() {
        val developerPlanMinuteAlone = StatedLimits(requestsPerDay = null, tokensPerMinute = 250_000)

        assertEquals(
            staleAgainstGroqRow(developerPlanMinuteAlone),
            groqRow.checkStated(GPT_OSS_120B, developerPlanMinuteAlone, responseUsage),
        )
    }

    @Test
    fun `a response that states no limit checks nothing`() {
        val nothingStated = StatedLimits(requestsPerDay = null, tokensPerMinute = null)

        assertEquals(Outcome.Success(Unit), groqRow.checkStated(GPT_OSS_120B, nothingStated, responseUsage))
    }
}
