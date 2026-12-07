package com.emm.mygame.ai.drafting.application

import com.emm.mygame.ai.contentreview.application.ANSWER_TIME
import com.emm.mygame.ai.contentreview.application.ClockWait
import com.emm.mygame.ai.contentreview.application.DEFAULT_RETRY_WAIT
import com.emm.mygame.ai.contentreview.application.Journal
import com.emm.mygame.ai.contentreview.application.LONGEST_RETRY_WAIT
import com.emm.mygame.ai.contentreview.application.MovableClock
import com.emm.mygame.ai.contentreview.application.ScriptedVerdictModel
import com.emm.mygame.ai.contentreview.application.TEN_O_CLOCK
import com.emm.mygame.ai.contentreview.application.ledgerOf
import com.emm.mygame.ai.contentreview.application.parametersOfFourThousandTokensARequest
import com.emm.mygame.ai.contentreview.application.reviewPrompt
import com.emm.mygame.ai.contentreview.domain.ModelVerdict
import com.emm.mygame.ai.contentreview.domain.homeRow
import com.emm.mygame.ai.drafting.domain.Draft
import com.emm.mygame.ai.drafting.domain.DraftingRunEnd
import com.emm.mygame.ai.drafting.domain.GatedDraft
import com.emm.mygame.ai.drafting.domain.JudgeEntry
import com.emm.mygame.ai.drafting.domain.JudgeHeader
import com.emm.mygame.ai.drafting.domain.JudgeRecorder
import com.emm.mygame.ai.drafting.domain.JudgedBefore
import com.emm.mygame.ai.drafting.domain.JudgingRecord
import com.emm.mygame.ai.run.domain.GPT_OSS_120B
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.SpendLedger
import com.emm.mygame.ai.run.domain.groqLimitTable
import java.time.Duration

fun draftOf(wordId: String, frame: String, fromLessonId: String = "home-3"): Draft =
    Draft(wordId = wordId, fromLessonId = fromLessonId, frame = frame)

fun passed(draft: Draft): GatedDraft.Passed =
    GatedDraft.Passed(draft = draft, row = homeRow().copy(wordId = draft.wordId, frame = draft.frame))

fun gateFailed(draft: Draft, vararg failures: String): GatedDraft.Failed =
    GatedDraft.Failed(draft = draft, failures = failures.toList())

class MemoryJudgeRecorder(private val journal: Journal) : JudgeRecorder {
    val headers: MutableList<JudgeHeader> = mutableListOf()
    val entries: MutableList<JudgeEntry> = mutableListOf()
    val ends: MutableList<DraftingRunEnd> = mutableListOf()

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

    override fun recordEnd(end: DraftingRunEnd): Outcome<Unit> {
        journal.note("end")
        ends += end
        return Outcome.Success(Unit)
    }
}

class JudgingScene(answers: List<Outcome<ModelVerdict>> = emptyList(), answerTime: Duration = ANSWER_TIME) {
    val clock: MovableClock = MovableClock(TEN_O_CLOCK)
    val journal: Journal = Journal()
    val wait: ClockWait = ClockWait(clock)
    val model: ScriptedVerdictModel = ScriptedVerdictModel(clock, journal, answers, answerTime)
    val recorder: MemoryJudgeRecorder = MemoryJudgeRecorder(journal)

    fun execute(run: JudgingRun): Outcome<JudgingRecord> =
        JudgeGatedDrafts(groqLimitTable(), clock, model, wait, recorder).execute(run) { journal.note("plan") }
}

fun judgingRun(
    vararg gatedDrafts: GatedDraft,
    judgedBefore: List<JudgedBefore> = emptyList(),
    retryCount: Int = 0,
    ledger: SpendLedger = ledgerOf(requests = 30, tokens = 100_000),
): JudgingRun = JudgingRun(
    judge = GPT_OSS_120B,
    prompt = reviewPrompt(),
    gatedDrafts = gatedDrafts.toList(),
    judgedBefore = judgedBefore,
    parameters = parametersOfFourThousandTokensARequest(),
    ledger = ledger,
    retryCount = retryCount,
    defaultRetryWait = DEFAULT_RETRY_WAIT,
    longestRetryWait = LONGEST_RETRY_WAIT,
)
