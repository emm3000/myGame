package com.emm.mygame.ai.call.domain

import com.emm.mygame.ai.run.domain.DatasetId
import com.emm.mygame.ai.run.domain.ExampleId
import com.emm.mygame.ai.run.domain.GPT_OSS_20B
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
import java.time.Duration
import java.time.Instant

const val CALL_TEMPLATE: String =
    "Speak as Dana.\nDana: What happened?\n{{conversation}}\nNot said yet: {{unsaid}}\nGoodbye: {{goodbye}}\n"

val SCRIPTED_CALLS: DatasetId = DatasetId(name = "scripted", version = 1)

val workOut: CallPhrase =
    CallPhrase("work out", listOf("work out", "works out", "worked out", "working out"), mayStandApart = true)

val runOut: CallPhrase =
    CallPhrase("run out", listOf("run out", "runs out", "ran out", "running out"), mayStandApart = false)

val callParameters: ModelParameters = ModelParameters(
    maxCompletionTokens = 400,
    reasoningEffort = ReasoningEffort.Low,
    seed = 7,
    temperature = 0.8,
    topP = 1.0,
)

fun callPrompt(): CallPrompt = (CallPrompt.of(PromptId("call-dana-1"), CALL_TEMPLATE) as Outcome.Success).value

fun callCandidate(): CallCandidate =
    CallCandidate(model = GPT_OSS_20B, prompt = callPrompt(), parameters = callParameters)

fun callExample(id: String, isLast: Boolean = false, unsaid: List<CallPhrase> = listOf(workOut)): CallExample =
    CallExample(
        id = ExampleId(id),
        kind = ReplyKind.Plain,
        phrases = listOf(workOut, runOut),
        turn = CallTurn(exchanges = emptyList(), reply = "The login is broken.", unsaid = unsaid, isLast = isLast),
    )

fun answeredLine(line: String, promptTokens: Long? = 250, requestsLeft: Long? = 99): Outcome<ModelLine> =
    Outcome.Success(
        ModelLine(
            line = line,
            servedModel = GPT_OSS_20B,
            usage = TokenUsage.WithUsage(300),
            promptTokens = promptTokens,
            cachedTokens = 0,
            completionTokens = 50,
            requestsLeft = requestsLeft,
        ),
    )

fun callEntry(
    example: CallExample,
    answer: Outcome<ModelLine>,
    latency: Duration = Duration.ofMillis(800),
    promptBytes: Int = 1_000,
): CallEntry = CallEntry(example.id, PromptBytes(promptBytes), answer, latency)

fun offSchemaLine(requestsLeft: Long? = null): Outcome<ModelLine> =
    Outcome.Failure(RunFailure.AnswerOffSchema(GPT_OSS_20B, TokenUsage.NoUsage, requestsLeft = requestsLeft))

fun callRecord(entries: List<CallEntry>, end: RunEnd = RunEnd.Complete): CallRecord = CallRecord(
    header = RunHeader(
        candidate = GPT_OSS_20B,
        prompt = PromptId("call-dana-1"),
        start = Instant.parse("2026-12-27T10:00:00Z"),
        dataset = SCRIPTED_CALLS,
        parameters = callParameters,
        candidateCap = RequestsAndTokens(requests = 24, tokens = 95_000),
        candidateMost = RequestsAndTokens(requests = 24, tokens = 90_000),
    ),
    entries = entries,
    end = end,
)
