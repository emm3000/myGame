package com.emm.mygame.ai.call.infrastructure

import com.emm.mygame.ai.call.domain.CallEntry
import com.emm.mygame.ai.call.domain.ModelLine
import com.emm.mygame.ai.run.domain.DatasetId
import com.emm.mygame.ai.run.domain.ExampleId
import com.emm.mygame.ai.run.domain.ModelParameters
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptBytes
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.domain.ReasoningEffort
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.RunHeader
import com.emm.mygame.ai.run.domain.TokenUsage
import com.emm.mygame.ai.run.infrastructure.GPT_OSS_20B
import com.emm.mygame.ai.run.infrastructure.GROQ_REFUSED_GENERATION
import com.emm.mygame.ai.run.infrastructure.JsonLinesRecord
import com.emm.mygame.ai.run.infrastructure.TEST_JSON
import com.emm.mygame.ai.run.infrastructure.runRecordFailures
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.time.Instant

private val header = RunHeader(
    candidate = GPT_OSS_20B,
    prompt = PromptId("call-dana-1"),
    start = Instant.parse("2026-12-28T14:02:07Z"),
    dataset = DatasetId(name = "moved-demo", version = 1),
    parameters = ModelParameters(
        maxCompletionTokens = 400,
        reasoningEffort = ReasoningEffort.Low,
        seed = 7,
        temperature = 0.8,
        topP = 1.0,
    ),
    candidateCap = RequestsAndTokens(requests = 24, tokens = 95_000),
    candidateMost = RequestsAndTokens(requests = 24, tokens = 90_000),
)

private val spoken: Outcome<ModelLine> = Outcome.Success(
    ModelLine(
        line = "Who can fix it?",
        servedModel = GPT_OSS_20B,
        usage = TokenUsage.WithUsage(480),
        promptTokens = 430,
        cachedTokens = 128,
        completionTokens = 50,
        requestsLeft = 99,
    ),
)

private val refused: Outcome<ModelLine> = Outcome.Failure(
    RunFailure.AnswerOffSchema(GPT_OSS_20B, TokenUsage.NoUsage, GROQ_REFUSED_GENERATION, requestsLeft = 98),
)

class JsonLinesCallRecorderTest(@param:TempDir private val runs: Path) {
    @Test
    fun `records a spoken line and a refused one, each with its prompt's bytes and the requests left`() {
        val recorder = JsonLinesCallRecorder(JsonLinesRecord(runs, TEST_JSON, runRecordFailures))

        recorder.recordHeader(header)
        recorder.recordEntry(entry("call-1-reply-2", spoken))
        recorder.recordEntry(entry("call-1-reply-4", refused))
        recorder.recordEnd(RunEnd.Complete)

        val expected: String = """
            {"line":"entry","example":"call-1-reply-2","promptBytes":1700,"callerLine":"Who can fix it?","failure":null,"servedModel":"openai/gpt-oss-20b","usageTokens":480,"cachedTokens":128,"promptTokens":430,"completionTokens":50,"errorCode":null,"errorMessage":null,"failedGeneration":null,"requestsLeft":99,"latencyMs":650}
            {"line":"entry","example":"call-1-reply-4","promptBytes":1700,"callerLine":null,"failure":"AnswerOffSchema","servedModel":null,"usageTokens":null,"cachedTokens":null,"promptTokens":null,"completionTokens":null,"errorCode":"json_validate_failed","errorMessage":"Failed to generate JSON. Please adjust your prompt. See 'failed_generation' for more details.","failedGeneration":"{\"kind\": \"corrected\", \"correction\": \"I need two tick","requestsLeft":98,"latencyMs":650}
            {"line":"end","end":"complete","failure":null}
        """.trimIndent()
        val file: Path = runs.resolve("20261228T140207Z-openai_gpt-oss-20b-call-dana-1.jsonl")
        assertEquals(expected, Files.readAllLines(file).drop(1).joinToString("\n"))
    }
}

private fun entry(example: String, answer: Outcome<ModelLine>): CallEntry =
    CallEntry(ExampleId(example), PromptBytes(1_700), answer, Duration.ofMillis(650))
