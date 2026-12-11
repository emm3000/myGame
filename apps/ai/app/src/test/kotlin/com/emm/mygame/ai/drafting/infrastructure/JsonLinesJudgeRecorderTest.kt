package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.contentreview.domain.ModelVerdict
import com.emm.mygame.ai.contentreview.domain.Verdict
import com.emm.mygame.ai.drafting.domain.Draft
import com.emm.mygame.ai.drafting.domain.DraftingFailure
import com.emm.mygame.ai.drafting.domain.FrameKey
import com.emm.mygame.ai.drafting.domain.JudgeEntry
import com.emm.mygame.ai.drafting.domain.JudgeHeader
import com.emm.mygame.ai.drafting.domain.JudgedBefore
import com.emm.mygame.ai.drafting.domain.LessonId
import com.emm.mygame.ai.drafting.domain.WordId
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelParameters
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.domain.ReasoningEffort
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.TokenUsage
import com.emm.mygame.ai.run.infrastructure.JsonLinesRecord
import com.emm.mygame.ai.run.infrastructure.TEST_JSON
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.time.Instant

private val judge = ModelId("openai/gpt-oss-120b")

private val header = JudgeHeader(
    judge = judge,
    prompt = PromptId("content-review-1"),
    start = Instant.parse("2026-12-05T08:30:00Z"),
    parameters = ModelParameters(
        maxCompletionTokens = 512,
        reasoningEffort = ReasoningEffort.Low,
        seed = 7,
        temperature = 0.0,
        topP = 1.0,
    ),
    judgeCap = RequestsAndTokens(requests = 30, tokens = 100_000),
    judgeMost = RequestsAndTokens(requests = 3, tokens = 9_000),
    skipped = listOf(JudgedBefore(FrameKey(wordId = WordId("give"), frame = "Give it."), answer = "ok")),
)

private fun judged(draft: Draft, answer: Outcome<ModelVerdict>, latencyMillis: Long): JudgeEntry =
    JudgeEntry.Judged(draft, answer, Duration.ofMillis(latencyMillis))

class JsonLinesJudgeRecorderTest(@param:TempDir private val runs: Path) {
    @Test
    fun `every line is written byte for byte as earlier records hold it`() {
        val recorder = JsonLinesJudgeRecorder(JsonLinesRecord(runs, TEST_JSON, draftingRecordFailures))
        val keep = Draft(WordId("keep"), LessonId("home-5"), "Keep the café.")
        val hold = Draft(WordId("hold"), LessonId("home-6"), "Hold on.")
        val take = Draft(WordId("take"), LessonId("home-4"), "Take it.")

        recorder.recordHeader(header)
        recorder.recordEntry(JudgeEntry.GateFailed(take, listOf("gap_fit", "no anchor")))
        recorder.recordEntry(
            judged(keep, Outcome.Success(ModelVerdict(Verdict.Ok, judge, "fp_9c1d", TokenUsage.WithUsage(640))), 1_250),
        )
        recorder.recordEntry(
            judged(hold, Outcome.Success(ModelVerdict(Verdict.NotSpeech, judge, null, TokenUsage.NoUsage)), 800),
        )
        recorder.recordEntry(
            judged(hold, Outcome.Failure(RunFailure.AnswerOffSchema(judge, TokenUsage.WithUsage(77))), 60),
        )
        recorder.recordEntry(
            judged(hold, Outcome.Failure(RunFailure.ServedOtherModel(judge, ModelId("openai/gpt-oss-20b"))), 90),
        )
        recorder.recordEnd(RunEnd.Stopped(DraftingFailure.DraftsUnwritable("kept.json", "cannot write")))

        val expected: String = """
            {"line":"header","step":"judge","judge":"openai/gpt-oss-120b","prompt":"content-review-1","start":"2026-12-05T08:30:00Z","parameters":{"maxCompletionTokens":512,"reasoningEffort":"low","seed":7,"temperature":0.0,"topP":1.0},"judgeCap":{"requests":30,"tokens":100000},"judgeMost":{"requests":3,"tokens":9000},"skipped":[{"wordId":"give","frame":"Give it.","answer":"ok"}]}
            {"line":"entry","wordId":"take","fromLessonId":"home-4","frame":"Take it.","kept":false,"gateFailures":["gap_fit","no anchor"],"verdict":null,"failure":null,"servedModel":null,"fingerprint":null,"usageTokens":null,"latencyMs":null}
            {"line":"entry","wordId":"keep","fromLessonId":"home-5","frame":"Keep the café.","kept":true,"gateFailures":null,"verdict":"ok","failure":null,"servedModel":"openai/gpt-oss-120b","fingerprint":"fp_9c1d","usageTokens":640,"latencyMs":1250}
            {"line":"entry","wordId":"hold","fromLessonId":"home-6","frame":"Hold on.","kept":false,"gateFailures":null,"verdict":"not_speech","failure":null,"servedModel":"openai/gpt-oss-120b","fingerprint":null,"usageTokens":null,"latencyMs":800}
            {"line":"entry","wordId":"hold","fromLessonId":"home-6","frame":"Hold on.","kept":false,"gateFailures":null,"verdict":null,"failure":"AnswerOffSchema","servedModel":null,"fingerprint":null,"usageTokens":77,"latencyMs":60}
            {"line":"entry","wordId":"hold","fromLessonId":"home-6","frame":"Hold on.","kept":false,"gateFailures":null,"verdict":null,"failure":"ServedOtherModel","servedModel":"openai/gpt-oss-20b","fingerprint":null,"usageTokens":null,"latencyMs":90}
            {"line":"end","end":"stopped","failure":"DraftsUnwritable"}
        """.trimIndent() + "\n"
        val file: Path = runs.resolve("20261205T083000Z-openai_gpt-oss-120b-content-review-1.jsonl")
        assertEquals(expected, Files.readString(file))
    }
}
