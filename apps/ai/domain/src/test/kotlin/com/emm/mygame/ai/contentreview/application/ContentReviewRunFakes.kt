package com.emm.mygame.ai.contentreview.application

import com.emm.mygame.ai.contentreview.domain.ContentReviewFailure
import com.emm.mygame.ai.contentreview.domain.Dataset
import com.emm.mygame.ai.contentreview.domain.ModelParameters
import com.emm.mygame.ai.contentreview.domain.ModelVerdict
import com.emm.mygame.ai.contentreview.domain.Prompt
import com.emm.mygame.ai.contentreview.domain.PromptId
import com.emm.mygame.ai.contentreview.domain.ReasoningEffort
import com.emm.mygame.ai.contentreview.domain.RunEnd
import com.emm.mygame.ai.contentreview.domain.RunEntry
import com.emm.mygame.ai.contentreview.domain.RunHeader
import com.emm.mygame.ai.contentreview.domain.RunRecord
import com.emm.mygame.ai.contentreview.domain.RunRecorder
import com.emm.mygame.ai.contentreview.domain.Verdict
import com.emm.mygame.ai.contentreview.domain.VerdictModel
import com.emm.mygame.ai.contentreview.domain.VerdictRequest
import com.emm.mygame.ai.contentreview.domain.contentReviewV1
import com.emm.mygame.ai.contentreview.domain.example
import com.emm.mygame.ai.run.domain.GPT_OSS_120B
import com.emm.mygame.ai.run.domain.GROQ
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestEnd
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.SpendLedger
import com.emm.mygame.ai.run.domain.Vendor
import com.emm.mygame.ai.run.domain.Wait
import com.emm.mygame.ai.run.domain.groqLimitTable
import java.time.Duration
import java.time.Instant
import java.time.InstantSource

val TEN_O_CLOCK: Instant = Instant.parse("2026-12-03T10:00:00Z")

const val TOKENS_A_REQUEST: Long = 4_000

const val USED_TOKENS: Long = 900

val DEFAULT_RETRY_WAIT: Duration = Duration.ofSeconds(20)

val LONGEST_RETRY_WAIT: Duration = Duration.ofMinutes(5)

val ANSWER_TIME: Duration = Duration.ofMillis(1_200)

val CLOCK_STEP_BACK: Duration = Duration.ofSeconds(-2)

class MovableClock(private var now: Instant) : InstantSource {
    override fun instant(): Instant = now

    fun advanceBy(span: Duration) {
        now = now.plus(span)
    }

    fun moveTo(instant: Instant) {
        now = maxOf(now, instant)
    }
}

class Journal {
    private val _events: MutableList<String> = mutableListOf()
    val events: List<String> get() = _events

    fun note(event: String) {
        _events += event
    }
}

class ClockWait(private val clock: MovableClock) : Wait {
    private val _instants: MutableList<Instant> = mutableListOf()
    val instants: List<Instant> get() = _instants

    override fun until(instant: Instant) {
        _instants += instant
        clock.moveTo(instant)
    }
}

class ScriptedVerdictModel(
    private val clock: MovableClock,
    private val journal: Journal,
    answers: List<Outcome<ModelVerdict>>,
    private val answerTime: Duration,
) : VerdictModel {
    override val vendor: Vendor = GROQ
    private val answersLeft: ArrayDeque<Outcome<ModelVerdict>> = ArrayDeque(answers)
    private val _sentAt: MutableList<Instant> = mutableListOf()
    private val _requests: MutableList<VerdictRequest> = mutableListOf()
    val sentAt: List<Instant> get() = _sentAt
    val requests: List<VerdictRequest> get() = _requests

    override fun verdictOn(request: VerdictRequest): Outcome<ModelVerdict> {
        journal.note("call")
        _sentAt += clock.instant()
        _requests += request
        clock.advanceBy(answerTime)
        return answersLeft.removeFirstOrNull() ?: okAnswer()
    }
}

class MemoryRecorder(private val journal: Journal) : RunRecorder {
    var header: RunHeader? = null
        private set
    private val _entries: MutableList<RunEntry> = mutableListOf()
    val entries: List<RunEntry> get() = _entries
    var end: RunEnd? = null
        private set

    override fun recordHeader(header: RunHeader): Outcome<Unit> {
        journal.note("header")
        this.header = header
        return Outcome.Success(Unit)
    }

    override fun recordEntry(entry: RunEntry): Outcome<Unit> {
        journal.note("entry ${entry.example.value}")
        _entries += entry
        return Outcome.Success(Unit)
    }

    override fun recordEnd(end: RunEnd): Outcome<Unit> {
        journal.note("end")
        this.end = end
        return Outcome.Success(Unit)
    }
}

enum class RecordStep {
    Header,
    Entry,
    End,
}

class UnwritableRecorder(private val failure: RunFailure, private val from: RecordStep) : RunRecorder {
    override fun recordHeader(header: RunHeader): Outcome<Unit> = writing(RecordStep.Header)

    override fun recordEntry(entry: RunEntry): Outcome<Unit> = writing(RecordStep.Entry)

    override fun recordEnd(end: RunEnd): Outcome<Unit> = writing(RecordStep.End)

    private fun writing(step: RecordStep): Outcome<Unit> =
        if (step >= from) Outcome.Failure(failure) else Outcome.Success(Unit)
}

fun diskFull(): RunFailure = ContentReviewFailure.RecordUnwritable(file = "record.jsonl", reason = "disk full")

class RunScene(answers: List<Outcome<ModelVerdict>> = emptyList(), answerTime: Duration = ANSWER_TIME) {
    val clock: MovableClock = MovableClock(TEN_O_CLOCK)
    val journal: Journal = Journal()
    val model: ScriptedVerdictModel = ScriptedVerdictModel(clock, journal, answers, answerTime)
    val wait: ClockWait = ClockWait(clock)
    val recorder: MemoryRecorder = MemoryRecorder(journal)

    fun execute(run: ContentReviewRun, recorder: RunRecorder = this.recorder): Outcome<RunEnd> {
        val review = RunContentReview(groqLimitTable(), clock, model, wait, recorder)
        return when (val executed: Outcome<RunRecord> = review.execute(run) {}) {
            is Outcome.Failure -> executed
            is Outcome.Success -> Outcome.Success(executed.value.end)
        }
    }
}

fun okAnswer(usage: RequestEnd = RequestEnd.WithUsage(USED_TOKENS)): Outcome<ModelVerdict> = Outcome.Success(
    ModelVerdict(verdict = Verdict.Ok, servedModel = GPT_OSS_120B, fingerprint = "fp_1", usage = usage),
)

fun failed(failure: RunFailure): Outcome<ModelVerdict> = Outcome.Failure(failure)

fun datasetOf(exampleCount: Int): Dataset = Dataset(
    id = contentReviewV1(),
    examples = List(exampleCount) { index -> example(id = "example-${index + 1}", label = Verdict.Ok) },
)

fun reviewPrompt(): Prompt {
    val prompt: Outcome<Prompt> = Prompt.of(PromptId("content-review-1"), "Review: {{frame}}")
    return (prompt as Outcome.Success).value
}

fun parametersOfFourThousandTokensARequest(): ModelParameters = ModelParameters(
    maxCompletionTokens = 3_973,
    reasoningEffort = ReasoningEffort.Low,
    seed = 7,
    temperature = 0.0,
    topP = 1.0,
)

fun ledgerOf(requests: Long, tokens: Long): SpendLedger = SpendLedger(RequestsAndTokens(requests, tokens))

fun reviewRun(
    exampleCount: Int,
    retryCount: Int = 0,
    ledger: SpendLedger = ledgerOf(requests = 100, tokens = 100_000),
): ContentReviewRun = ContentReviewRun(
    candidate = GPT_OSS_120B,
    prompt = reviewPrompt(),
    dataset = datasetOf(exampleCount),
    parameters = parametersOfFourThousandTokensARequest(),
    ledger = ledger,
    retryCount = retryCount,
    defaultRetryWait = DEFAULT_RETRY_WAIT,
    longestRetryWait = LONGEST_RETRY_WAIT,
)
