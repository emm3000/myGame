package com.emm.mygame.ai.sentencefeedback.domain

import com.emm.mygame.ai.contentreview.domain.DatasetId
import com.emm.mygame.ai.contentreview.domain.ExampleId
import com.emm.mygame.ai.contentreview.domain.ModelParameters
import com.emm.mygame.ai.contentreview.domain.PromptId
import com.emm.mygame.ai.contentreview.domain.ReasoningEffort
import com.emm.mygame.ai.contentreview.domain.RunEnd
import com.emm.mygame.ai.contentreview.domain.RunHeader
import com.emm.mygame.ai.run.domain.GPT_OSS_120B
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestEnd
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunFailure
import java.time.Duration
import java.time.Instant

val JFLEG_V1: DatasetId = DatasetId(name = "jfleg", version = 1)

const val FEEDBACK_TEMPLATE: String = "Check the sentence.\nSentence:\n{{sentence}}\n"

val lowEffortParameters: ModelParameters = ModelParameters(
    maxCompletionTokens = 512,
    reasoningEffort = ReasoningEffort.Low,
    seed = 7,
    temperature = 0.0,
    topP = 1.0,
)

fun feedbackPrompt(template: String = FEEDBACK_TEMPLATE): FeedbackPrompt =
    (FeedbackPrompt.of(PromptId("sentence-feedback-1"), template) as Outcome.Success).value

fun feedbackCandidate(): FeedbackCandidate =
    FeedbackCandidate(model = GPT_OSS_120B, prompt = feedbackPrompt(), parameters = lowEffortParameters)

fun answered(feedback: SentenceFeedback): Outcome<ModelFeedback> = Outcome.Success(
    ModelFeedback(
        feedback = feedback,
        servedModel = GPT_OSS_120B,
        usage = RequestEnd.WithUsage(300),
        promptTokens = 250,
        cachedTokens = 0,
        completionTokens = 50,
    ),
)

fun offSchema(): Outcome<ModelFeedback> =
    Outcome.Failure(RunFailure.AnswerOffSchema(GPT_OSS_120B, RequestEnd.WithUsage(300)))

fun correctedExample(id: String, sentence: String, references: List<String>): FeedbackExample =
    FeedbackExample(id = ExampleId(id), sentence = sentence, references = references, label = FeedbackLabel.Corrected)

fun naturalExample(id: String, sentence: String): FeedbackExample = FeedbackExample(
    id = ExampleId(id),
    sentence = sentence,
    references = List(4) { sentence },
    label = FeedbackLabel.Natural,
)

fun feedbackHeader(): RunHeader = RunHeader(
    candidate = GPT_OSS_120B,
    prompt = PromptId("sentence-feedback-1"),
    start = Instant.parse("2026-12-04T10:00:00Z"),
    dataset = JFLEG_V1,
    parameters = lowEffortParameters,
    candidateCap = RequestsAndTokens(requests = 60, tokens = 100_000),
    candidateMost = RequestsAndTokens(requests = 60, tokens = 90_000),
)

fun feedbackRecord(answers: Map<FeedbackExample, Outcome<ModelFeedback>>, end: RunEnd): FeedbackRecord =
    FeedbackRecord(
        header = feedbackHeader(),
        entries = answers.map { (example, answer) ->
            FeedbackEntry(example = example.id, answer = answer, latency = Duration.ofMillis(800))
        },
        end = end,
    )
