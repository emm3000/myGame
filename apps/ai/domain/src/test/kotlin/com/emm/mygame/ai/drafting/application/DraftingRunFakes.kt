package com.emm.mygame.ai.drafting.application

import com.emm.mygame.ai.drafting.domain.Brief
import com.emm.mygame.ai.drafting.domain.BriefKey
import com.emm.mygame.ai.drafting.domain.DraftEntry
import com.emm.mygame.ai.drafting.domain.DraftHeader
import com.emm.mygame.ai.drafting.domain.DraftModel
import com.emm.mygame.ai.drafting.domain.DraftParameters
import com.emm.mygame.ai.drafting.domain.DraftRecorder
import com.emm.mygame.ai.drafting.domain.DraftRequest
import com.emm.mygame.ai.drafting.domain.DraftingRecord
import com.emm.mygame.ai.drafting.domain.EarlierDraftRecord
import com.emm.mygame.ai.drafting.domain.ModelDrafts
import com.emm.mygame.ai.drafting.domain.ThinkingLevel
import com.emm.mygame.ai.drafting.domain.draftPromptOf
import com.emm.mygame.ai.run.domain.BytesPerToken
import com.emm.mygame.ai.run.domain.ClockWait
import com.emm.mygame.ai.run.domain.GOOGLE
import com.emm.mygame.ai.run.domain.Limit
import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.MovableClock
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RetryPolicy
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.SpendLedger
import com.emm.mygame.ai.run.domain.Vendor
import com.emm.mygame.ai.run.domain.WindowLimits
import java.time.Duration
import java.time.Instant

val HYDROGEN: ModelId = ModelId("gemini-4-hydrogen")

const val DRAFT_PROMPT_TEMPLATE: String = "Draft for {{lemma}}."

const val TOKENS_A_DRAFT_REQUEST: Long = 1_015

val DRAFTING_START: Instant = Instant.parse("2026-12-04T09:00:00Z")

val DRAFT_ANSWER_TIME: Duration = Duration.ofSeconds(4)

fun geminiTable(): LimitTable = LimitTable(
    models = mapOf(
        HYDROGEN to ModelLimits(
            vendor = GOOGLE,
            perMinute = WindowLimits(requests = Limit.Of(5), tokens = Limit.Of(250_000)),
            perDay = WindowLimits(requests = Limit.Of(20), tokens = Limit.None),
            bytesPerToken = BytesPerToken.Unmeasured,
        ),
    ),
)

fun draftParameters(): DraftParameters = DraftParameters(
    maxOutputTokens = 1_000,
    thinkingLevel = ThinkingLevel.Low,
    seed = 7,
    temperature = 1.0,
    topP = 0.95,
)

class ScriptedDraftModel(
    private val answers: List<Outcome<ModelDrafts>>,
    private val clock: MovableClock,
    private val answerTime: Duration,
) : DraftModel {
    override val vendor: Vendor = GOOGLE
    private val _requests: MutableList<DraftRequest> = mutableListOf()
    val requests: List<DraftRequest> get() = _requests

    override fun draftsOn(request: DraftRequest): Outcome<ModelDrafts> {
        _requests += request
        clock.advanceBy(answerTime)
        return answers[_requests.size - 1]
    }
}

class MemoryDraftRecorder : DraftRecorder {
    val headers: MutableList<DraftHeader> = mutableListOf()
    val entries: MutableList<DraftEntry> = mutableListOf()
    val ends: MutableList<RunEnd> = mutableListOf()

    override fun recordHeader(header: DraftHeader): Outcome<Unit> {
        headers += header
        return Outcome.Success(Unit)
    }

    override fun recordEntry(entry: DraftEntry): Outcome<Unit> {
        entries += entry
        return Outcome.Success(Unit)
    }

    override fun recordEnd(end: RunEnd): Outcome<Unit> {
        ends += end
        return Outcome.Success(Unit)
    }
}

class DraftingScene(
    answers: List<Outcome<ModelDrafts>> = emptyList(),
    answerTime: Duration = DRAFT_ANSWER_TIME,
    private val earlierRecords: List<EarlierDraftRecord> = emptyList(),
) {
    val clock: MovableClock = MovableClock(DRAFTING_START)
    val wait: ClockWait = ClockWait(clock)
    val model: ScriptedDraftModel = ScriptedDraftModel(answers, clock, answerTime)
    val recorder: MemoryDraftRecorder = MemoryDraftRecorder()

    fun execute(run: DraftingRun): Outcome<RunEnd> {
        val drafting = DraftLaterFrames(geminiTable(), clock, model, wait, recorder) { Outcome.Success(earlierRecords) }
        return when (val executed: Outcome<DraftingRecord> = drafting.execute(run) {}) {
            is Outcome.Failure -> executed
            is Outcome.Success -> Outcome.Success(executed.value.end)
        }
    }
}

fun draftingRun(
    briefs: List<Brief>,
    ledger: SpendLedger = SpendLedger(RequestsAndTokens(requests = 10, tokens = 300_000)),
    retryCount: Int = 0,
): DraftingRun = DraftingRun(
    candidate = HYDROGEN,
    prompt = draftPromptOf(DRAFT_PROMPT_TEMPLATE),
    briefs = briefs,
    parameters = draftParameters(),
    ledger = ledger,
    retries = RetryPolicy(
        count = retryCount,
        defaultWait = Duration.ofSeconds(10),
        longestWait = Duration.ofSeconds(60),
    ),
)

fun draftedBy(run: DraftingRun, vararg briefs: BriefKey): EarlierDraftRecord =
    EarlierDraftRecord(run.prompt.id, run.candidate, briefs.toSet())
