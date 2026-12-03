package com.emm.mygame.ai.run.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class StatedLimitsTest {
    private val groqRow: ModelLimits = groqFreePlanRow()

    private fun staleAgainstGroqRow(stated: StatedLimits): Outcome<Unit> = Outcome.Failure(
        RunFailure.StaleLimits(
            model = GPT_OSS_120B,
            tableRequestsPerDay = Limit.Of(1_000),
            statedRequestsPerDay = stated.requestsPerDay,
            tableTokensPerMinute = Limit.Of(8_000),
            statedTokensPerMinute = stated.tokensPerMinute,
        ),
    )

    @Test
    fun `limits stated as the row's requests a day and tokens a minute confirm the row`() {
        val stated = StatedLimits(requestsPerDay = 1_000, tokensPerMinute = 8_000)

        assertEquals(Outcome.Success(Unit), groqRow.checkStated(GPT_OSS_120B, stated))
    }

    @Test
    fun `another number of requests a day than the row's answers stale limits naming both numbers`() {
        val developerPlanDay = StatedLimits(requestsPerDay = 500_000, tokensPerMinute = 8_000)

        assertEquals(staleAgainstGroqRow(developerPlanDay), groqRow.checkStated(GPT_OSS_120B, developerPlanDay))
    }

    @Test
    fun `another number of tokens a minute than the row's answers stale limits naming both numbers`() {
        val developerPlanMinute = StatedLimits(requestsPerDay = 1_000, tokensPerMinute = 250_000)

        assertEquals(staleAgainstGroqRow(developerPlanMinute), groqRow.checkStated(GPT_OSS_120B, developerPlanMinute))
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
        )
        assertEquals(Outcome.Failure(expected), rowWithNoDayRequests.checkStated(GPT_OSS_120B, stated))
    }
}
