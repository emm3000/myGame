package com.emm.mygame.ai.contentreview.application

import com.emm.mygame.ai.run.domain.ANSWER_TIME
import com.emm.mygame.ai.run.domain.GPT_OSS_120B
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.TokenUsage
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.SpendLedger
import com.emm.mygame.ai.run.domain.TEN_O_CLOCK
import com.emm.mygame.ai.run.domain.ledgerOf
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Instant

class RunContentReviewSpendTest {
    @Test
    fun `every request is sent no earlier than the instant the pacer booked, which the wait reaches first`() {
        val scene = RunScene()

        scene.execute(reviewRun(exampleCount = 3))

        val booked: List<Instant> = listOf(
            TEN_O_CLOCK,
            TEN_O_CLOCK.plus(ANSWER_TIME),
            TEN_O_CLOCK.plusSeconds(60),
        )
        assertEquals(booked, scene.wait.instants)
        assertEquals(booked, scene.model.sentAt)
    }

    @Test
    fun `every request is reserved before it is sent, so a ledger with two left sends two and stops`() {
        val scene = RunScene()
        val ledger: SpendLedger = ledgerOf(requests = 3, tokens = 12_000)
        ledger.reserve(tokens = 0)

        val end: Outcome<RunEnd> = scene.execute(reviewRun(exampleCount = 3, ledger = ledger))

        val capReached = RunFailure.CapReached(
            most = RequestsAndTokens(requests = 1, tokens = TOKENS_A_REQUEST),
            left = RequestsAndTokens(requests = 0, tokens = 12_000 - 2 * USED_TOKENS),
        )
        assertEquals(Outcome.Success(RunEnd.Stopped(capReached)), end)
        assertEquals(RunEnd.Stopped(capReached), scene.recorder.end)
        assertEquals(2, scene.model.requests.size)
    }

    @Test
    fun `each reservation settles once with its answer's usage, giving back the tokens not used`() {
        val scene = RunScene()
        val ledger: SpendLedger = ledgerOf(requests = 100, tokens = 100_000)

        val end: Outcome<RunEnd> = scene.execute(reviewRun(exampleCount = 2, ledger = ledger))

        assertEquals(Outcome.Success(RunEnd.Complete), end)
        assertEquals(RequestsAndTokens(requests = 98, tokens = 100_000 - 2 * USED_TOKENS), ledger.left())
    }

    @Test
    fun `a request that fails with no usage keeps its whole reservation, and its retry reserves anew`() {
        val scene = RunScene(answers = listOf(failed(RunFailure.ModelUnreachable(GPT_OSS_120B))))
        val ledger: SpendLedger = ledgerOf(requests = 100, tokens = 100_000)

        scene.execute(reviewRun(exampleCount = 1, retryCount = 1, ledger = ledger))

        val left = RequestsAndTokens(requests = 98, tokens = 100_000 - TOKENS_A_REQUEST - USED_TOKENS)
        assertEquals(left, ledger.left())
    }

    @Test
    fun `a failure that carries its response's usage settles with that usage`() {
        val offSchema = RunFailure.AnswerOffSchema(model = GPT_OSS_120B, usage = TokenUsage.WithUsage(tokens = 500))
        val scene = RunScene(answers = listOf(failed(offSchema)))
        val ledger: SpendLedger = ledgerOf(requests = 100, tokens = 100_000)

        scene.execute(reviewRun(exampleCount = 1, ledger = ledger))

        assertEquals(RequestsAndTokens(requests = 99, tokens = 100_000 - 500), ledger.left())
    }

    @Test
    fun `a usage above its reservation stops the run, recorded as its end`() {
        val scene = RunScene(answers = listOf(okAnswer(usage = TokenUsage.WithUsage(tokens = 4_500))))

        val end: Outcome<RunEnd> = scene.execute(reviewRun(exampleCount = 2, retryCount = 1))

        val above = RunFailure.UsageAboveReservation(reservedTokens = TOKENS_A_REQUEST, usedTokens = 4_500)
        assertEquals(Outcome.Success(RunEnd.Stopped(above)), end)
        assertEquals(RunEnd.Stopped(above), scene.recorder.end)
        assertEquals(1, scene.model.requests.size)
    }
}
