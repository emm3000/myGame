package com.emm.mygame.ai.contentreview.domain

import com.emm.mygame.ai.run.domain.DatasetId
import com.emm.mygame.ai.run.domain.ExampleId
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelParameters
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.domain.ReasoningEffort
import com.emm.mygame.ai.run.domain.TokenUsage
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.RunHeader
import java.time.Duration
import java.time.Instant

fun homeRow(): WorksheetRow = WorksheetRow(
    wordId = "lesson-1-1",
    word = "home",
    frame = "When do you go ___?",
    glossEs = "hogar",
    definition = "the place where you live",
    anchorFrame = "This is my home.",
    filledGaps = listOf("When do you go school?", "When do you go office?"),
)

fun example(id: String, label: Verdict): Example =
    Example(id = ExampleId(id), row = homeRow(), commit = "9cef79824", label = label)

fun contentReviewV1(): DatasetId = DatasetId(name = "content-review", version = 1)

fun answerOf(verdict: Verdict): Outcome<ModelVerdict> = Outcome.Success(
    ModelVerdict(
        verdict = verdict,
        servedModel = ModelId("openai/gpt-oss-120b"),
        fingerprint = "fp_1",
        usage = TokenUsage.WithUsage(tokens = 900),
    ),
)

fun unreachable(): Outcome<ModelVerdict> = Outcome.Failure(RunFailure.ModelUnreachable(ModelId("openai/gpt-oss-120b")))

fun entryOf(example: String, answer: Outcome<ModelVerdict>): ReviewEntry =
    ReviewEntry(example = ExampleId(example), answer = answer, latency = Duration.ofMillis(1_200))

fun runHeader(start: Instant, dataset: DatasetId): RunHeader = RunHeader(
    candidate = ModelId("openai/gpt-oss-120b"),
    prompt = PromptId("content-review-1"),
    start = start,
    dataset = dataset,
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
