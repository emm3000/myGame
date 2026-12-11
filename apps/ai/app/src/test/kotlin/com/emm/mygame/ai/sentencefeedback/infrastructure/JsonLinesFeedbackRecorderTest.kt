package com.emm.mygame.ai.sentencefeedback.infrastructure

import com.emm.mygame.ai.run.domain.DatasetId
import com.emm.mygame.ai.run.domain.ExampleId
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelParameters
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.domain.ReasoningEffort
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.RunHeader
import com.emm.mygame.ai.run.domain.TokenUsage
import com.emm.mygame.ai.run.infrastructure.JsonLinesRecord
import com.emm.mygame.ai.run.infrastructure.TEST_JSON
import com.emm.mygame.ai.run.infrastructure.runRecordFailures
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackEntry
import com.emm.mygame.ai.sentencefeedback.domain.ModelFeedback
import com.emm.mygame.ai.sentencefeedback.domain.SentenceFeedback
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.time.Instant

private val candidate = ModelId("openai/gpt-oss-120b")

private val header = RunHeader(
    candidate = candidate,
    prompt = PromptId("sentence-feedback-2"),
    start = Instant.parse("2026-12-11T14:02:07.123456Z"),
    dataset = DatasetId(name = "jfleg", version = 2),
    parameters = ModelParameters(
        maxCompletionTokens = 512,
        reasoningEffort = ReasoningEffort.Low,
        seed = 7,
        temperature = 0.0,
        topP = 1.0,
    ),
    candidateCap = RequestsAndTokens(requests = 60, tokens = 55_000),
    candidateMost = RequestsAndTokens(requests = 60, tokens = 54_000),
)

private fun answered(
    example: String,
    feedback: SentenceFeedback,
    usage: TokenUsage,
    cachedTokens: Long?,
): FeedbackEntry = FeedbackEntry(
    example = ExampleId(example),
    answer = Outcome.Success(
        ModelFeedback(
            feedback = feedback,
            servedModel = candidate,
            usage = usage,
            promptTokens = 300,
            cachedTokens = cachedTokens,
            completionTokens = 110,
        ),
    ),
    latency = Duration.ofMillis(700),
)

private fun failed(example: String, failure: RunFailure): FeedbackEntry =
    FeedbackEntry(example = ExampleId(example), answer = Outcome.Failure(failure), latency = Duration.ofMillis(40))

class JsonLinesFeedbackRecorderTest(@param:TempDir private val runs: Path) {
    @Test
    fun `every line is written byte for byte as earlier records hold it`() {
        val recorder = JsonLinesFeedbackRecorder(JsonLinesRecord(runs, TEST_JSON, runRecordFailures))

        recorder.recordHeader(header)
        recorder.recordEntry(answered("jfleg-1", SentenceFeedback.Natural, TokenUsage.WithUsage(410), 256))
        recorder.recordEntry(
            answered("jfleg-2", SentenceFeedback.Corrected("She doesn't like the café."), TokenUsage.NoUsage, null),
        )
        recorder.recordEntry(answered("jfleg-3", SentenceFeedback.Unclear, TokenUsage.WithUsage(300), 0))
        recorder.recordEntry(failed("jfleg-4", RunFailure.AnswerOffSchema(candidate, TokenUsage.WithUsage(512))))
        recorder.recordEntry(failed("jfleg-5", RunFailure.RateLimited(candidate, retryAfter = null)))
        recorder.recordEntry(failed("jfleg-6", RunFailure.ServedOtherModel(candidate, ModelId("openai/gpt-oss-20b"))))
        recorder.recordEnd(RunEnd.Complete)

        val expected: String = """
            {"line":"header","candidate":"openai/gpt-oss-120b","prompt":"sentence-feedback-2","start":"2026-12-11T14:02:07.123456Z","dataset":{"name":"jfleg","version":2},"parameters":{"maxCompletionTokens":512,"reasoningEffort":"low","seed":7,"temperature":0.0,"topP":1.0},"candidateCap":{"requests":60,"tokens":55000},"candidateMost":{"requests":60,"tokens":54000}}
            {"line":"entry","example":"jfleg-1","kind":"natural","correction":null,"failure":null,"servedModel":"openai/gpt-oss-120b","usageTokens":410,"cachedTokens":256,"promptTokens":300,"completionTokens":110,"errorCode":null,"errorMessage":null,"failedGeneration":null,"latencyMs":700}
            {"line":"entry","example":"jfleg-2","kind":"corrected","correction":"She doesn't like the café.","failure":null,"servedModel":"openai/gpt-oss-120b","usageTokens":null,"cachedTokens":null,"promptTokens":300,"completionTokens":110,"errorCode":null,"errorMessage":null,"failedGeneration":null,"latencyMs":700}
            {"line":"entry","example":"jfleg-3","kind":"unclear","correction":null,"failure":null,"servedModel":"openai/gpt-oss-120b","usageTokens":300,"cachedTokens":0,"promptTokens":300,"completionTokens":110,"errorCode":null,"errorMessage":null,"failedGeneration":null,"latencyMs":700}
            {"line":"entry","example":"jfleg-4","kind":null,"correction":null,"failure":"AnswerOffSchema","servedModel":null,"usageTokens":512,"cachedTokens":null,"promptTokens":null,"completionTokens":null,"errorCode":null,"errorMessage":null,"failedGeneration":null,"latencyMs":40}
            {"line":"entry","example":"jfleg-5","kind":null,"correction":null,"failure":"RateLimited","servedModel":null,"usageTokens":null,"cachedTokens":null,"promptTokens":null,"completionTokens":null,"errorCode":null,"errorMessage":null,"failedGeneration":null,"latencyMs":40}
            {"line":"entry","example":"jfleg-6","kind":null,"correction":null,"failure":"ServedOtherModel","servedModel":"openai/gpt-oss-20b","usageTokens":null,"cachedTokens":null,"promptTokens":null,"completionTokens":null,"errorCode":null,"errorMessage":null,"failedGeneration":null,"latencyMs":40}
            {"line":"end","end":"complete","failure":null}
        """.trimIndent() + "\n"
        val file: Path = runs.resolve("20261211T140207Z-openai_gpt-oss-120b-sentence-feedback-2.jsonl")
        assertEquals(expected, Files.readString(file))
    }

    @Test
    fun `an answered entry keeps its prompt and completion tokens`() {
        val recorder = JsonLinesFeedbackRecorder(JsonLinesRecord(runs, TEST_JSON, runRecordFailures))
        val tokened = FeedbackEntry(
            example = ExampleId("jfleg-7"),
            answer = Outcome.Success(
                ModelFeedback(
                    feedback = SentenceFeedback.Natural,
                    servedModel = candidate,
                    usage = TokenUsage.WithUsage(1_026),
                    promptTokens = 812,
                    cachedTokens = 512,
                    completionTokens = 214,
                ),
            ),
            latency = Duration.ofMillis(650),
        )

        recorder.recordHeader(header)
        recorder.recordEntry(tokened)

        val file: Path = runs.resolve("20261211T140207Z-openai_gpt-oss-120b-sentence-feedback-2.jsonl")
        val expected =
            """{"line":"entry","example":"jfleg-7","kind":"natural","correction":null,"failure":null,""" +
                """"servedModel":"openai/gpt-oss-120b","usageTokens":1026,"cachedTokens":512,""" +
                """"promptTokens":812,"completionTokens":214,""" +
                """"errorCode":null,"errorMessage":null,"failedGeneration":null,"latencyMs":650}"""
        assertEquals(expected, Files.readAllLines(file).last())
    }

    @Test
    fun `a rejected request's end line keeps its status and error code`() {
        val coded: String = stoppedEndLine(runs.resolve("coded"), RunFailure.RequestRejected(candidate, 400, "bad"))
        val uncoded: String = stoppedEndLine(runs.resolve("uncoded"), RunFailure.RequestRejected(candidate, 401, null))

        val expected: String = """
            {"line":"end","end":"stopped","failure":"RequestRejected","status":400,"errorCode":"bad"}
            {"line":"end","end":"stopped","failure":"RequestRejected","status":401,"errorCode":null}
        """.trimIndent()
        assertEquals(expected, "$coded\n$uncoded")
    }

    private fun stoppedEndLine(directory: Path, failure: RunFailure): String {
        val recorder = JsonLinesFeedbackRecorder(JsonLinesRecord(directory, TEST_JSON, runRecordFailures))
        recorder.recordHeader(header)
        recorder.recordEnd(RunEnd.Stopped(failure))
        val file: Path = directory.resolve("20261211T140207Z-openai_gpt-oss-120b-sentence-feedback-2.jsonl")
        return Files.readAllLines(file).last()
    }
}
