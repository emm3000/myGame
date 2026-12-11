package com.emm.mygame.ai.contentreview.application

import com.emm.mygame.ai.contentreview.domain.ReviewEntry
import com.emm.mygame.ai.contentreview.domain.VerdictRequest
import com.emm.mygame.ai.contentreview.domain.contentReviewV1
import com.emm.mygame.ai.run.domain.ANSWER_TIME
import com.emm.mygame.ai.run.domain.CLOCK_STEP_BACK
import com.emm.mygame.ai.run.domain.ExampleId
import com.emm.mygame.ai.run.domain.GPT_OSS_120B
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.RunHeader
import com.emm.mygame.ai.run.domain.TEN_O_CLOCK
import com.emm.mygame.ai.run.domain.ledgerOf
import com.emm.mygame.ai.run.domain.parametersOfFourThousandTokensARequest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.Duration

class RunContentReviewTest {
    @Test
    fun `a plan the admission refuses sends nothing and records nothing`() {
        val scene = RunScene()

        val end: Outcome<RunEnd> = scene.execute(reviewRun(exampleCount = 2, ledger = ledgerOf(1, 4_000)))

        val overCap = RunFailure.OverCap(
            model = GPT_OSS_120B,
            most = RequestsAndTokens(requests = 2, tokens = 8_000),
            cap = RequestsAndTokens(requests = 1, tokens = 4_000),
        )
        assertEquals(Outcome.Failure(overCap), end)
        assertEquals(emptyList<String>(), scene.journal.events)
    }

    @Test
    fun `the admitted most and the clock's start reach the record's header before the first call`() {
        val scene = RunScene()
        val run: ContentReviewRun = reviewRun(exampleCount = 2, retryCount = 1)

        scene.execute(run)

        val header = RunHeader(
            candidate = GPT_OSS_120B,
            prompt = PromptId("content-review-1"),
            start = TEN_O_CLOCK,
            dataset = contentReviewV1(),
            parameters = parametersOfFourThousandTokensARequest(),
            candidateCap = RequestsAndTokens(requests = 100, tokens = 100_000),
            candidateMost = RequestsAndTokens(requests = 4, tokens = 16_000),
        )
        assertEquals(header, scene.recorder.header)
        assertEquals(listOf("header", "call"), scene.journal.events.take(2))
    }

    @Test
    fun `each example's answer is recorded once, in the dataset's order, and the run ends complete`() {
        val scene = RunScene()

        val end: Outcome<RunEnd> = scene.execute(reviewRun(exampleCount = 2))

        assertEquals(Outcome.Success(RunEnd.Complete), end)
        assertEquals(
            listOf("header", "call", "entry example-1", "call", "entry example-2", "end"),
            scene.journal.events,
        )
        assertEquals(RunEnd.Complete, scene.recorder.end)
    }

    @Test
    fun `each request renders its own example's row through the prompt with the run's parameters`() {
        val scene = RunScene()

        scene.execute(reviewRun(exampleCount = 1))

        val request: VerdictRequest = scene.model.requests.single()
        assertEquals(GPT_OSS_120B, request.model)
        assertEquals("Review: When do you go ___?", request.prompt)
        assertEquals(parametersOfFourThousandTokensARequest(), request.parameters)
    }

    @Test
    fun `an answer's latency is the clock's span around its call, never the wait before it`() {
        val scene = RunScene()

        scene.execute(reviewRun(exampleCount = 3))

        val third = ReviewEntry(example = ExampleId("example-3"), answer = okAnswer(), latency = ANSWER_TIME)
        assertEquals(third, scene.recorder.entries[2])
        assertEquals(Duration.ofSeconds(60), Duration.between(TEN_O_CLOCK, scene.model.sentAt[2]))
    }

    @Test
    fun `a header the recorder cannot write stops the run with its own failure and sends nothing`() {
        val scene = RunScene()

        val end: Outcome<RunEnd> =
            scene.execute(reviewRun(exampleCount = 2), UnwritableRecorder(diskFull(), from = RecordStep.Header))

        assertEquals(Outcome.Failure(diskFull()), end)
        assertNull(scene.model.sentAt.firstOrNull())
    }

    @Test
    fun `an entry the recorder cannot write stops the run with its own failure and sends no later example`() {
        val scene = RunScene()

        val end: Outcome<RunEnd> =
            scene.execute(reviewRun(exampleCount = 2), UnwritableRecorder(diskFull(), from = RecordStep.Entry))

        assertEquals(Outcome.Failure(diskFull()), end)
        assertEquals(1, scene.model.requests.size)
    }

    @Test
    fun `an end the recorder cannot write is answered as its failure for a complete run`() {
        val scene = RunScene()

        val end: Outcome<RunEnd> =
            scene.execute(reviewRun(exampleCount = 1), UnwritableRecorder(diskFull(), from = RecordStep.End))

        assertEquals(Outcome.Failure(diskFull()), end)
    }

    @Test
    fun `an end the recorder cannot write is answered as its failure for a stopped run`() {
        val scene = RunScene(answers = listOf(failed(RunFailure.ModelGone(GPT_OSS_120B))))

        val end: Outcome<RunEnd> =
            scene.execute(reviewRun(exampleCount = 1), UnwritableRecorder(diskFull(), from = RecordStep.End))

        assertEquals(Outcome.Failure(diskFull()), end)
    }

    @Test
    fun `a clock that steps back between a request and its answer records a zero latency`() {
        val scene = RunScene(answerTime = CLOCK_STEP_BACK)

        val outcome: Outcome<RunEnd> = scene.execute(reviewRun(exampleCount = 2))

        assertEquals(Outcome.Success(RunEnd.Complete), outcome)
        assertEquals(listOf(Duration.ZERO, Duration.ZERO), scene.recorder.entries.map(ReviewEntry::latency))
    }
}
