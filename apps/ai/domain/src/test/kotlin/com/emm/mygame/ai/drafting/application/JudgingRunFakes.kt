package com.emm.mygame.ai.drafting.application

import com.emm.mygame.ai.contentreview.application.ScriptedVerdictModel
import com.emm.mygame.ai.contentreview.application.reviewPrompt
import com.emm.mygame.ai.contentreview.domain.ModelVerdict
import com.emm.mygame.ai.contentreview.domain.homeRow
import com.emm.mygame.ai.drafting.domain.Draft
import com.emm.mygame.ai.drafting.domain.EarlierJudgeRecord
import com.emm.mygame.ai.drafting.domain.GatedDraft
import com.emm.mygame.ai.drafting.domain.JudgeEntry
import com.emm.mygame.ai.drafting.domain.JudgeHeader
import com.emm.mygame.ai.drafting.domain.JudgeIdentity
import com.emm.mygame.ai.drafting.domain.JudgeRecorder
import com.emm.mygame.ai.drafting.domain.JudgedBefore
import com.emm.mygame.ai.drafting.domain.JudgingRecord
import com.emm.mygame.ai.drafting.domain.LessonId
import com.emm.mygame.ai.drafting.domain.WordId
import com.emm.mygame.ai.run.domain.ANSWER_TIME
import com.emm.mygame.ai.run.domain.ClockWait
import com.emm.mygame.ai.run.domain.DEFAULT_RETRY_WAIT
import com.emm.mygame.ai.run.domain.GPT_OSS_120B
import com.emm.mygame.ai.run.domain.Journal
import com.emm.mygame.ai.run.domain.LONGEST_RETRY_WAIT
import com.emm.mygame.ai.run.domain.MovableClock
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RetryPolicy
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.SpendLedger
import com.emm.mygame.ai.run.domain.TEN_O_CLOCK
import com.emm.mygame.ai.run.domain.groqLimitTable
import com.emm.mygame.ai.run.domain.ledgerOf
import com.emm.mygame.ai.run.domain.parametersOfFourThousandTokensARequest
import java.time.Duration

fun draftOf(wordId: String, frame: String, fromLessonId: String = "home-3"): Draft =
    Draft(wordId = WordId(wordId), fromLessonId = LessonId(fromLessonId), frame = frame)

fun passed(draft: Draft): GatedDraft.Passed =
    GatedDraft.Passed(draft = draft, row = homeRow().copy(wordId = draft.wordId.value, frame = draft.frame))

fun gateFailed(draft: Draft, vararg failures: String): GatedDraft.Failed =
    GatedDraft.Failed(draft = draft, failures = failures.toList())

class MemoryJudgeRecorder(private val journal: Journal) : JudgeRecorder {
    val headers: MutableList<JudgeHeader> = mutableListOf()
    val entries: MutableList<JudgeEntry> = mutableListOf()
    val ends: MutableList<RunEnd> = mutableListOf()

    override fun recordHeader(header: JudgeHeader): Outcome<Unit> {
        journal.note("header")
        headers += header
        return Outcome.Success(Unit)
    }

    override fun recordEntry(entry: JudgeEntry): Outcome<Unit> {
        journal.note("entry ${entry.draft.frame}")
        entries += entry
        return Outcome.Success(Unit)
    }

    override fun recordEnd(end: RunEnd): Outcome<Unit> {
        journal.note("end")
        ends += end
        return Outcome.Success(Unit)
    }
}

class JudgingScene(
    answers: List<Outcome<ModelVerdict>> = emptyList(),
    answerTime: Duration = ANSWER_TIME,
    private val earlierRecords: List<EarlierJudgeRecord> = emptyList(),
) {
    val clock: MovableClock = MovableClock(TEN_O_CLOCK)
    val journal: Journal = Journal()
    val wait: ClockWait = ClockWait(clock)
    val model: ScriptedVerdictModel = ScriptedVerdictModel(clock, journal, answers, answerTime)
    val recorder: MemoryJudgeRecorder = MemoryJudgeRecorder(journal)

    fun execute(run: JudgingRun): Outcome<JudgingRecord> =
        JudgeGatedDrafts(groqLimitTable(), clock, model, wait, recorder) { Outcome.Success(earlierRecords) }
            .execute(run) { journal.note("plan") }
}

fun judgingRun(
    vararg gatedDrafts: GatedDraft,
    retryCount: Int = 0,
    ledger: SpendLedger = ledgerOf(requests = 30, tokens = 100_000),
): JudgingRun = JudgingRun(
    judge = GPT_OSS_120B,
    prompt = reviewPrompt(),
    gatedDrafts = gatedDrafts.toList(),
    parameters = parametersOfFourThousandTokensARequest(),
    ledger = ledger,
    retries = RetryPolicy(count = retryCount, defaultWait = DEFAULT_RETRY_WAIT, longestWait = LONGEST_RETRY_WAIT),
)

fun judgedBy(run: JudgingRun, vararg answers: JudgedBefore): EarlierJudgeRecord =
    EarlierJudgeRecord(JudgeIdentity(run.prompt.id, run.judge, run.parameters), answers.toList())
