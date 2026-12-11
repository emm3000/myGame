package com.emm.mygame.ai.contentreview.infrastructure

import com.emm.mygame.ai.contentreview.domain.ModelVerdict
import com.emm.mygame.ai.contentreview.domain.ReviewEntry
import com.emm.mygame.ai.contentreview.domain.Verdict
import com.emm.mygame.ai.run.domain.DatasetId
import com.emm.mygame.ai.run.domain.ExampleId
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelParameters
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.domain.ReasoningEffort
import com.emm.mygame.ai.run.domain.TokenUsage
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.RunHeader
import com.emm.mygame.ai.run.infrastructure.JsonLinesRecord
import com.emm.mygame.ai.run.infrastructure.TEST_JSON
import com.emm.mygame.ai.run.infrastructure.runRecordFailures
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import tools.jackson.databind.JsonNode
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.time.Instant
import java.util.stream.Stream

private val header = RunHeader(
    candidate = ModelId("openai/gpt-oss-120b"),
    prompt = PromptId("content-review-1"),
    start = Instant.parse("2026-12-03T10:15:30.250Z"),
    dataset = DatasetId(name = "content-review", version = 1),
    parameters = ModelParameters(
        maxCompletionTokens = 4_096,
        reasoningEffort = ReasoningEffort.Medium,
        seed = 7,
        temperature = 0.0,
        topP = 1.0,
    ),
    candidateCap = RequestsAndTokens(requests = 40, tokens = 120_000),
    candidateMost = RequestsAndTokens(requests = 36, tokens = 110_000),
)

private val candidate = ModelId("openai/gpt-oss-120b")

private fun answered(
    example: String,
    verdict: Verdict,
    usage: TokenUsage,
    latencyMillis: Long,
): ReviewEntry = ReviewEntry(
    example = ExampleId(example),
    answer = Outcome.Success(
        ModelVerdict(verdict = verdict, servedModel = candidate, fingerprint = "fp_3f2a", usage = usage),
    ),
    latency = Duration.ofMillis(latencyMillis),
)

private fun failed(example: String, failure: RunFailure, latencyMillis: Long): ReviewEntry =
    ReviewEntry(
        example = ExampleId(example),
        answer = Outcome.Failure(failure),
        latency = Duration.ofMillis(latencyMillis),
    )

private const val RECORD_FILE_NAME: String = "20261203T101530Z-openai_gpt-oss-120b-content-review-1.jsonl"

class JsonLinesReviewRecorderTest(@param:TempDir private val directory: Path) {
    private val recorder: JsonLinesReviewRecorder =
        JsonLinesReviewRecorder(JsonLinesRecord(directory, TEST_JSON, runRecordFailures))

    private val recordFile: Path = directory.resolve(RECORD_FILE_NAME)

    private fun linesOf(file: Path): List<JsonNode> = Files.readAllLines(file).map(TEST_JSON::readTree)

    private fun jsonOf(text: String): JsonNode = TEST_JSON.readTree(text)

    private fun fileNamesIn(folder: Path): List<String> =
        Files.list(folder).use { files: Stream<Path> -> files.map { file: Path -> file.fileName.toString() }.toList() }

    @Test
    fun `the header is the first line of a file named for its start to the second, its model and its prompt`() {
        val outcome: Outcome<Unit> = recorder.recordHeader(header)

        assertEquals(Outcome.Success(Unit), outcome)
        assertEquals(listOf(RECORD_FILE_NAME), fileNamesIn(directory))
        assertEquals(
            listOf(
                jsonOf(
                    """
                    {"line": "header", "candidate": "openai/gpt-oss-120b", "prompt": "content-review-1",
                     "start": "2026-12-03T10:15:30.250Z", "dataset": {"name": "content-review", "version": 1},
                     "parameters": {"maxCompletionTokens": 4096, "reasoningEffort": "medium", "seed": 7,
                                    "temperature": 0.0, "topP": 1.0},
                     "candidateCap": {"requests": 40, "tokens": 120000},
                     "candidateMost": {"requests": 36, "tokens": 110000}}
                    """,
                ),
            ),
            linesOf(recordFile),
        )
    }

    @Test
    fun `an answered example's line holds its id, verdict name, served model, fingerprint, usage and latency`() {
        recorder.recordHeader(header)

        val outcome: Outcome<Unit> = recorder.recordEntry(
            answered("home-1", Verdict.GapFit, TokenUsage.WithUsage(tokens = 812), latencyMillis = 1_534),
        )

        assertEquals(Outcome.Success(Unit), outcome)
        assertEquals(
            jsonOf(
                """
                {"line": "entry", "example": "home-1", "verdict": "gap_fit", "failure": null,
                 "servedModel": "openai/gpt-oss-120b", "fingerprint": "fp_3f2a", "usageTokens": 812, "latencyMs": 1534}
                """,
            ),
            linesOf(recordFile).last(),
        )
    }

    @Test
    fun `an answer with no usage records its usage as null`() {
        recorder.recordHeader(header)

        recorder.recordEntry(answered("home-1", Verdict.Ok, TokenUsage.NoUsage, latencyMillis = 900))

        assertEquals(jsonOf("null"), linesOf(recordFile).last().get("usageTokens"))
    }

    @Test
    fun `a failed example's line names the failure and holds no verdict, model, fingerprint or usage`() {
        recorder.recordHeader(header)

        recorder.recordEntry(failed("home-2", RunFailure.RateLimited(candidate, retryAfter = null), latencyMillis = 40))

        assertEquals(
            jsonOf(
                """
                {"line": "entry", "example": "home-2", "verdict": null, "failure": "RateLimited",
                 "servedModel": null, "fingerprint": null, "usageTokens": null, "latencyMs": 40}
                """,
            ),
            linesOf(recordFile).last(),
        )
    }

    @Test
    fun `a failure that carries the response's usage records its tokens`() {
        recorder.recordHeader(header)

        recorder.recordEntry(
            failed(
                "home-3",
                RunFailure.AnswerOffSchema(candidate, TokenUsage.WithUsage(tokens = 1_026)),
                latencyMillis = 70,
            ),
        )

        assertEquals(
            jsonOf(
                """
                {"line": "entry", "example": "home-3", "verdict": null, "failure": "AnswerOffSchema",
                 "servedModel": null, "fingerprint": null, "usageTokens": 1026, "latencyMs": 70}
                """,
            ),
            linesOf(recordFile).last(),
        )
    }

    @Test
    fun `a response of another model records the model it served`() {
        recorder.recordHeader(header)
        val served = ModelId("openai/gpt-oss-20b")

        recorder.recordEntry(
            failed(
                "home-4",
                RunFailure.ServedOtherModel(requested = candidate, served = served),
                latencyMillis = 80,
            ),
        )

        assertEquals(
            jsonOf(
                """
                {"line": "entry", "example": "home-4", "verdict": null, "failure": "ServedOtherModel",
                 "servedModel": "openai/gpt-oss-20b", "fingerprint": null, "usageTokens": null, "latencyMs": 80}
                """,
            ),
            linesOf(recordFile).last(),
        )
    }

    @Test
    fun `the last line of a complete run says complete`() {
        recorder.recordHeader(header)
        recorder.recordEntry(answered("home-1", Verdict.Ok, TokenUsage.NoUsage, latencyMillis = 900))

        val outcome: Outcome<Unit> = recorder.recordEnd(RunEnd.Complete)

        assertEquals(Outcome.Success(Unit), outcome)
        assertEquals(
            listOf("header", "entry", "end"),
            linesOf(recordFile).map { line: JsonNode -> line.get("line").stringValue() },
        )
        assertEquals(jsonOf("""{"line": "end", "end": "complete", "failure": null}"""), linesOf(recordFile).last())
    }

    @Test
    fun `the last line of a stopped run names the stopping failure`() {
        recorder.recordHeader(header)

        recorder.recordEnd(RunEnd.Stopped(RunFailure.ModelGone(candidate)))

        assertEquals(
            jsonOf("""{"line": "end", "end": "stopped", "failure": "ModelGone"}"""),
            linesOf(recordFile).last(),
        )
    }

    @Test
    fun `every line is written byte for byte as earlier records hold it`() {
        recorder.recordHeader(header)
        recorder.recordEntry(answered("home-1", Verdict.GapFit, TokenUsage.WithUsage(tokens = 812), 1_534))
        recorder.recordEntry(answered("home-2", Verdict.Ok, TokenUsage.NoUsage, latencyMillis = 900))
        recorder.recordEntry(
            failed("home-3", RunFailure.AnswerOffSchema(candidate, TokenUsage.WithUsage(1_026)), latencyMillis = 70),
        )
        recorder.recordEntry(
            failed("home-4", RunFailure.ServedOtherModel(candidate, ModelId("openai/gpt-oss-20b")), latencyMillis = 80),
        )
        recorder.recordEnd(RunEnd.Stopped(RunFailure.ModelGone(candidate)))

        val expected: String = """
            {"line":"header","candidate":"openai/gpt-oss-120b","prompt":"content-review-1","start":"2026-12-03T10:15:30.250Z","dataset":{"name":"content-review","version":1},"parameters":{"maxCompletionTokens":4096,"reasoningEffort":"medium","seed":7,"temperature":0.0,"topP":1.0},"candidateCap":{"requests":40,"tokens":120000},"candidateMost":{"requests":36,"tokens":110000}}
            {"line":"entry","example":"home-1","verdict":"gap_fit","failure":null,"servedModel":"openai/gpt-oss-120b","fingerprint":"fp_3f2a","usageTokens":812,"latencyMs":1534}
            {"line":"entry","example":"home-2","verdict":"ok","failure":null,"servedModel":"openai/gpt-oss-120b","fingerprint":"fp_3f2a","usageTokens":null,"latencyMs":900}
            {"line":"entry","example":"home-3","verdict":null,"failure":"AnswerOffSchema","servedModel":null,"fingerprint":null,"usageTokens":1026,"latencyMs":70}
            {"line":"entry","example":"home-4","verdict":null,"failure":"ServedOtherModel","servedModel":"openai/gpt-oss-20b","fingerprint":null,"usageTokens":null,"latencyMs":80}
            {"line":"end","end":"stopped","failure":"ModelGone"}
        """.trimIndent() + "\n"
        assertEquals(expected, Files.readString(recordFile))
    }

    @Test
    fun `every line is in the file as soon as it is recorded, before the run ends`() {
        recorder.recordHeader(header)
        recorder.recordEntry(answered("home-1", Verdict.Ok, TokenUsage.NoUsage, latencyMillis = 900))
        recorder.recordEntry(failed("home-2", RunFailure.ModelUnreachable(candidate), latencyMillis = 60_000))

        assertEquals(
            listOf("home-1", "home-2"),
            linesOf(recordFile).drop(1).map { line: JsonNode -> line.get("example").stringValue() },
        )
    }

    @Test
    fun `a file that already exists is never overwritten and answers a failure naming its path`() {
        Files.writeString(recordFile, "an earlier run\n")

        val outcome: Outcome<Unit> = recorder.recordHeader(header)

        assertEquals(
            Outcome.Failure(RunFailure.RecordUnwritable(recordFile.toString(), "already exists")),
            outcome,
        )
        assertEquals("an earlier run\n", Files.readString(recordFile))
    }

    @Test
    fun `a directory that does not exist yet is made before the file`() {
        val runs: Path = directory.resolve("runs")

        val outcome: Outcome<Unit> =
            JsonLinesReviewRecorder(JsonLinesRecord(runs, TEST_JSON, runRecordFailures)).recordHeader(header)

        assertEquals(Outcome.Success(Unit), outcome)
        assertEquals(1, linesOf(runs.resolve(RECORD_FILE_NAME)).size)
    }

    @Test
    fun `a directory that cannot be made answers a failure naming it`() {
        val notADirectory: Path = Files.writeString(directory.resolve("runs"), "")

        val recorderInFile =
            JsonLinesReviewRecorder(JsonLinesRecord(notADirectory, TEST_JSON, runRecordFailures))

        val outcome: Outcome<Unit> = recorderInFile.recordHeader(header)

        assertEquals(
            Outcome.Failure(
                RunFailure.RecordUnwritable(
                    file = notADirectory.toString(),
                    reason = "cannot make the directory: FileAlreadyExistsException",
                ),
            ),
            outcome,
        )
    }

    @Test
    fun `a line the file can no longer take answers a failure naming the file`() {
        recorder.recordHeader(header)
        Files.delete(recordFile)

        val outcome: Outcome<Unit> =
            recorder.recordEntry(answered("home-1", Verdict.Ok, TokenUsage.NoUsage, latencyMillis = 900))

        assertEquals(
            Outcome.Failure(
                RunFailure.RecordUnwritable(recordFile.toString(), "cannot write: NoSuchFileException"),
            ),
            outcome,
        )
    }
}
