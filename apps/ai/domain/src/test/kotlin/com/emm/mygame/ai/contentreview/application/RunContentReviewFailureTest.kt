package com.emm.mygame.ai.contentreview.application

import com.emm.mygame.ai.contentreview.domain.ExampleId
import com.emm.mygame.ai.contentreview.domain.ModelVerdict
import com.emm.mygame.ai.contentreview.domain.RunEnd
import com.emm.mygame.ai.contentreview.domain.RunEntry
import com.emm.mygame.ai.run.domain.GPT_OSS_120B
import com.emm.mygame.ai.run.domain.GPT_OSS_20B
import com.emm.mygame.ai.run.domain.Limit
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestEnd
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.SpendLedger
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.time.Duration
import java.time.Instant

private val firstAnswered: Instant = TEN_O_CLOCK.plus(ANSWER_TIME)

class RunContentReviewFailureTest {
    @Test
    fun `a rate limit waits its retry-after, retries, and only the last answer is recorded`() {
        val rateLimited = RunFailure.RateLimited(model = GPT_OSS_120B, retryAfter = Duration.ofSeconds(30))
        val scene = RunScene(answers = listOf(failed(rateLimited)))

        val end: Outcome<RunEnd> = scene.execute(reviewRun(exampleCount = 1, retryCount = 1))

        assertEquals(Outcome.Success(RunEnd.Complete), end)
        assertEquals(listOf(TEN_O_CLOCK, firstAnswered.plusSeconds(30)), scene.model.sentAt)
        val entry = RunEntry(example = ExampleId("example-1"), answer = okAnswer(), latency = ANSWER_TIME)
        assertEquals(listOf(entry), scene.recorder.entries)
    }

    @Test
    fun `a rate limit that names no retry-after waits the run's bounded default`() {
        val scene = RunScene(answers = listOf(failed(RunFailure.RateLimited(model = GPT_OSS_120B, retryAfter = null))))

        scene.execute(reviewRun(exampleCount = 1, retryCount = 1))

        assertEquals(listOf(TEN_O_CLOCK, firstAnswered.plus(DEFAULT_RETRY_WAIT)), scene.model.sentAt)
    }

    @Test
    fun `a retry-after past the run's longest wait stops the run without waiting`() {
        val pastLongest: Duration = LONGEST_RETRY_WAIT.plusSeconds(1)
        val scene = RunScene(answers = listOf(failed(RunFailure.RateLimited(GPT_OSS_120B, pastLongest))))

        val end: Outcome<RunEnd> = scene.execute(reviewRun(exampleCount = 1, retryCount = 2))

        val stopped = RunEnd.Stopped(
            RunFailure.RetryWaitPastLongest(model = GPT_OSS_120B, wait = pastLongest, longest = LONGEST_RETRY_WAIT),
        )
        assertEquals(Outcome.Success(stopped), end)
        assertEquals(stopped, scene.recorder.end)
        assertEquals(listOf(TEN_O_CLOCK), scene.wait.instants)
    }

    @Test
    fun `a retry-after equal to the run's longest wait is still waited out`() {
        val scene = RunScene(answers = listOf(failed(RunFailure.RateLimited(GPT_OSS_120B, LONGEST_RETRY_WAIT))))

        val end: Outcome<RunEnd> = scene.execute(reviewRun(exampleCount = 1, retryCount = 1))

        assertEquals(Outcome.Success(RunEnd.Complete), end)
    }

    @Test
    fun `an unreachable model is asked again within the retry count`() {
        val scene = RunScene(answers = listOf(failed(RunFailure.ModelUnreachable(GPT_OSS_120B))))

        val end: Outcome<RunEnd> = scene.execute(reviewRun(exampleCount = 1, retryCount = 1))

        assertEquals(Outcome.Success(RunEnd.Complete), end)
        assertEquals(2, scene.model.requests.size)
    }

    @Test
    fun `a spent retry count stops the run after one attempt plus the retry count, naming the last failure`() {
        val unreachable = RunFailure.ModelUnreachable(GPT_OSS_120B)
        val scene = RunScene(answers = List(4) { failed(unreachable) })

        val end: Outcome<RunEnd> = scene.execute(reviewRun(exampleCount = 2, retryCount = 2))

        val stopped = RunEnd.Stopped(RunFailure.RetriesSpent(retryCount = 2, last = unreachable))
        assertEquals(Outcome.Success(stopped), end)
        assertEquals(stopped, scene.recorder.end)
        assertEquals(3, scene.model.requests.size)
    }

    @Test
    fun `each example has its own retry count`() {
        val unreachable: Outcome<ModelVerdict> = failed(RunFailure.ModelUnreachable(GPT_OSS_120B))
        val scene = RunScene(answers = listOf(unreachable, okAnswer(), unreachable, okAnswer()))

        val end: Outcome<RunEnd> = scene.execute(reviewRun(exampleCount = 2, retryCount = 1))

        assertEquals(Outcome.Success(RunEnd.Complete), end)
        assertEquals(4, scene.model.requests.size)
    }

    @Test
    fun `an answer off the schema is recorded as that example's answer and the run goes on`() {
        val offSchema: Outcome<ModelVerdict> =
            failed(RunFailure.AnswerOffSchema(model = GPT_OSS_120B, usage = RequestEnd.WithUsage(USED_TOKENS)))
        val scene = RunScene(answers = listOf(offSchema))

        val end: Outcome<RunEnd> = scene.execute(reviewRun(exampleCount = 2, retryCount = 1))

        assertEquals(Outcome.Success(RunEnd.Complete), end)
        assertEquals(listOf(offSchema, okAnswer()), scene.recorder.entries.map(RunEntry::answer))
        assertEquals(2, scene.model.requests.size)
    }

    @ParameterizedTest
    @MethodSource("com.emm.mygame.ai.contentreview.application.RunContentReviewFailureTestKt#stoppingFailures")
    fun `a failure that stops the run is recorded as its end, settled with its usage, retried never`(
        stop: StoppingFailure,
    ) {
        val scene = RunScene(answers = listOf(failed(stop.failure)))
        val ledger: SpendLedger = ledgerOf(requests = 100, tokens = 100_000)

        val end: Outcome<RunEnd> = scene.execute(reviewRun(exampleCount = 2, retryCount = 2, ledger = ledger))

        assertEquals(Outcome.Success(RunEnd.Stopped(stop.failure)), end)
        assertEquals(RunEnd.Stopped(stop.failure), scene.recorder.end)
        assertEquals(1, scene.model.requests.size)
        assertEquals(RequestsAndTokens(requests = 99, tokens = 100_000 - stop.keptTokens), ledger.left())
    }
}

data class StoppingFailure(val failure: RunFailure, val keptTokens: Long)

fun stoppingFailures(): List<StoppingFailure> = listOf(
    StoppingFailure(RunFailure.ModelGone(GPT_OSS_120B), keptTokens = TOKENS_A_REQUEST),
    StoppingFailure(
        RunFailure.StaleLimits(
            model = GPT_OSS_120B,
            tableRequestsPerDay = Limit.Of(1_000),
            statedRequestsPerDay = 14_400,
            tableTokensPerMinute = Limit.Of(8_000),
            statedTokensPerMinute = 8_000,
            usage = RequestEnd.WithUsage(USED_TOKENS),
        ),
        keptTokens = USED_TOKENS,
    ),
    StoppingFailure(
        RunFailure.LimitHeaderUnreadable(
            model = GPT_OSS_120B,
            header = "x-ratelimit-limit-tokens",
            value = "lots",
            usage = RequestEnd.WithUsage(tokens = 800),
        ),
        keptTokens = 800,
    ),
    StoppingFailure(RunFailure.KeyMissing(variable = "GROQ_API_KEY"), keptTokens = TOKENS_A_REQUEST),
    StoppingFailure(
        RunFailure.ServedOtherModel(
            requested = GPT_OSS_120B,
            served = GPT_OSS_20B,
            usage = RequestEnd.WithUsage(tokens = 700),
        ),
        keptTokens = 700,
    ),
    StoppingFailure(RunFailure.RequestRejected(GPT_OSS_120B), keptTokens = TOKENS_A_REQUEST),
)
