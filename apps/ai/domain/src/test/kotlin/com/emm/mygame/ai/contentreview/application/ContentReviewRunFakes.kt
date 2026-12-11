package com.emm.mygame.ai.contentreview.application

import com.emm.mygame.ai.contentreview.domain.Dataset
import com.emm.mygame.ai.contentreview.domain.ModelVerdict
import com.emm.mygame.ai.contentreview.domain.ReviewPrompt
import com.emm.mygame.ai.contentreview.domain.ReviewEntry
import com.emm.mygame.ai.contentreview.domain.ReviewRecord
import com.emm.mygame.ai.contentreview.domain.ReviewRecorder
import com.emm.mygame.ai.contentreview.domain.Verdict
import com.emm.mygame.ai.contentreview.domain.VerdictModel
import com.emm.mygame.ai.contentreview.domain.VerdictRequest
import com.emm.mygame.ai.contentreview.domain.contentReviewV1
import com.emm.mygame.ai.contentreview.domain.example
import com.emm.mygame.ai.run.domain.ANSWER_TIME
import com.emm.mygame.ai.run.domain.ClockWait
import com.emm.mygame.ai.run.domain.DEFAULT_RETRY_WAIT
import com.emm.mygame.ai.run.domain.GPT_OSS_120B
import com.emm.mygame.ai.run.domain.GROQ
import com.emm.mygame.ai.run.domain.Journal
import com.emm.mygame.ai.run.domain.LONGEST_RETRY_WAIT
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.MovableClock
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.domain.TokenUsage
import com.emm.mygame.ai.run.domain.RetryPolicy
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.RunHeader
import com.emm.mygame.ai.run.domain.SpendLedger
import com.emm.mygame.ai.run.domain.TEN_O_CLOCK
import com.emm.mygame.ai.run.domain.Vendor
import com.emm.mygame.ai.run.domain.groqLimitTable
import com.emm.mygame.ai.run.domain.ledgerOf
import com.emm.mygame.ai.run.domain.parametersOfFourThousandTokensARequest
import java.time.Duration
import java.time.Instant

const val TOKENS_A_REQUEST: Long = 4_000

const val USED_TOKENS: Long = 900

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

    override fun verdictOn(request: VerdictRequest, limits: ModelLimits): Outcome<ModelVerdict> {
        journal.note("call")
        _sentAt += clock.instant()
        _requests += request
        clock.advanceBy(answerTime)
        return answersLeft.removeFirstOrNull() ?: okAnswer()
    }
}

class MemoryRecorder(private val journal: Journal) : ReviewRecorder {
    var header: RunHeader? = null
        private set
    private val _entries: MutableList<ReviewEntry> = mutableListOf()
    val entries: List<ReviewEntry> get() = _entries
    var end: RunEnd? = null
        private set

    override fun recordHeader(header: RunHeader): Outcome<Unit> {
        journal.note("header")
        this.header = header
        return Outcome.Success(Unit)
    }

    override fun recordEntry(entry: ReviewEntry): Outcome<Unit> {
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

class UnwritableRecorder(private val failure: RunFailure, private val from: RecordStep) : ReviewRecorder {
    override fun recordHeader(header: RunHeader): Outcome<Unit> = writing(RecordStep.Header)

    override fun recordEntry(entry: ReviewEntry): Outcome<Unit> = writing(RecordStep.Entry)

    override fun recordEnd(end: RunEnd): Outcome<Unit> = writing(RecordStep.End)

    private fun writing(step: RecordStep): Outcome<Unit> =
        if (step >= from) Outcome.Failure(failure) else Outcome.Success(Unit)
}

fun diskFull(): RunFailure = RunFailure.RecordUnwritable(file = "record.jsonl", reason = "disk full")

class RunScene(answers: List<Outcome<ModelVerdict>> = emptyList(), answerTime: Duration = ANSWER_TIME) {
    val clock: MovableClock = MovableClock(TEN_O_CLOCK)
    val journal: Journal = Journal()
    val model: ScriptedVerdictModel = ScriptedVerdictModel(clock, journal, answers, answerTime)
    val wait: ClockWait = ClockWait(clock)
    val recorder: MemoryRecorder = MemoryRecorder(journal)

    fun execute(run: ContentReviewRun, recorder: ReviewRecorder = this.recorder): Outcome<RunEnd> {
        val review = RunContentReview(groqLimitTable(), clock, model, wait, recorder)
        return when (val executed: Outcome<ReviewRecord> = review.execute(run) {}) {
            is Outcome.Failure -> executed
            is Outcome.Success -> Outcome.Success(executed.value.end)
        }
    }
}

fun okAnswer(usage: TokenUsage = TokenUsage.WithUsage(USED_TOKENS)): Outcome<ModelVerdict> = Outcome.Success(
    ModelVerdict(verdict = Verdict.Ok, servedModel = GPT_OSS_120B, fingerprint = "fp_1", usage = usage),
)

fun failed(failure: RunFailure): Outcome<ModelVerdict> = Outcome.Failure(failure)

fun datasetOf(exampleCount: Int): Dataset = Dataset(
    id = contentReviewV1(),
    examples = List(exampleCount) { index -> example(id = "example-${index + 1}", label = Verdict.Ok) },
)

fun reviewPrompt(): ReviewPrompt {
    val prompt: Outcome<ReviewPrompt> = ReviewPrompt.of(PromptId("content-review-1"), "Review: {{frame}}")
    return (prompt as Outcome.Success).value
}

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
    retries = RetryPolicy(count = retryCount, defaultWait = DEFAULT_RETRY_WAIT, longestWait = LONGEST_RETRY_WAIT),
)
