package com.emm.mygame.ai.contentreview.domain

import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestEnd
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

class RunRecordTest {
    @Test
    fun `a record holds one entry for each example at most`() {
        val first: RunEntry = entry(example = "home-1")
        val again: RunEntry = entry(example = "home-1")
        val tenOClock: RunHeader = header(start = Instant.parse("2026-12-03T10:00:00Z"))

        assertThrows(IllegalArgumentException::class.java) {
            RunRecord(header = tenOClock, entries = listOf(first, again), end = RunEnd.Complete)
        }
    }

    @Test
    fun `a run's day is the UTC day of its start`() {
        val justBeforeMidnight: RunHeader = header(start = Instant.parse("2026-12-03T23:59:59Z"))

        assertEquals(LocalDate.of(2026, 12, 3), justBeforeMidnight.day)
    }

    private fun entry(example: String): RunEntry = RunEntry(
        example = ExampleId(example),
        answer = Outcome.Success(
            ModelVerdict(
                verdict = Verdict.Ok,
                servedModel = ModelId("openai/gpt-oss-120b"),
                fingerprint = "fp_1",
                usage = RequestEnd.WithUsage(tokens = 900),
            ),
        ),
        latency = Duration.ofMillis(1_200),
    )

    private fun header(start: Instant): RunHeader = RunHeader(
        candidate = ModelId("openai/gpt-oss-120b"),
        prompt = PromptId("content-review-1"),
        start = start,
        dataset = contentReviewV1(),
        parameters = ModelParameters(
            maxCompletionTokens = 1_000,
            reasoningEffort = ReasoningEffort.Low,
            seed = 7,
            temperature = 0.0,
            topP = 1.0,
        ),
        candidateCap = RequestsAndTokens(requests = 10, tokens = 30_000),
        candidateMost = RequestsAndTokens(requests = 4, tokens = 12_000),
    )
}
