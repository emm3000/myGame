package com.emm.mygame.ai.drafting.application

import com.emm.mygame.ai.contentreview.domain.ModelVerdict
import com.emm.mygame.ai.contentreview.domain.VerdictModel
import com.emm.mygame.ai.contentreview.domain.VerdictRequest
import com.emm.mygame.ai.drafting.domain.EarlierJudgeRecord
import com.emm.mygame.ai.drafting.domain.EarlierJudgeRecords
import com.emm.mygame.ai.drafting.domain.FrameKey
import com.emm.mygame.ai.drafting.domain.GatedDraft
import com.emm.mygame.ai.drafting.domain.JudgeEntry
import com.emm.mygame.ai.drafting.domain.JudgeHeader
import com.emm.mygame.ai.drafting.domain.JudgeIdentity
import com.emm.mygame.ai.drafting.domain.JudgeRecorder
import com.emm.mygame.ai.drafting.domain.JudgedBefore
import com.emm.mygame.ai.drafting.domain.JudgingRecord
import com.emm.mygame.ai.run.application.BoundedRun
import com.emm.mygame.ai.run.application.RunEnded
import com.emm.mygame.ai.run.application.RunRequest
import com.emm.mygame.ai.run.application.StoppingAnswer
import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.ModelCall
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptBytes
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.Wait
import java.time.Duration
import java.time.InstantSource

class JudgeGatedDrafts(
    private val limits: LimitTable,
    private val clock: InstantSource,
    private val model: VerdictModel,
    private val wait: Wait,
    private val recorder: JudgeRecorder,
    private val earlierRecords: EarlierJudgeRecords,
) {
    fun execute(run: JudgingRun, onAdmitted: (JudgeHeader) -> Unit): Outcome<JudgingRecord> {
        val judgedBefore: List<JudgedBefore> = when (val read: Outcome<List<JudgedBefore>> = judgedBeforeOf(run)) {
            is Outcome.Failure -> return read
            is Outcome.Success -> read.value
        }
        val passed: List<GatedDraft.Passed> = run.gatedDrafts.filterIsInstance<GatedDraft.Passed>()
        val before: Map<FrameKey, JudgedBefore> = judgedBefore.associateBy(JudgedBefore::frame)
        val skipped: List<JudgedBefore> =
            passed.map { gated -> gated.draft.frameKey }.distinct().mapNotNull(before::get)
        val requests: List<RunRequest<ModelVerdict, JudgeEntry>> =
            passed.filter { gated -> gated.draft.frameKey !in before }
                .groupBy { gated -> gated.draft.frameKey }.values
                .map { sharing: List<GatedDraft.Passed> -> requestOn(run, sharing) }
        val gateFailed: List<JudgeEntry> = run.gatedDrafts.filterIsInstance<GatedDraft.Failed>()
            .map { failed: GatedDraft.Failed -> JudgeEntry.GateFailed(failed.draft, failed.failures) }
        val bounded: BoundedRun<JudgeHeader, JudgeEntry> =
            BoundedRun(limits, clock, wait, model.vendor, recorder, StoppingAnswer.Recorded)
        val ended: Outcome<RunEnded<JudgeHeader, JudgeEntry>> = bounded.execute(
            ledger = run.ledger,
            retries = run.retries,
            requests = requests,
            unsentEntries = gateFailed,
            headerOf = { judgeMost: RequestsAndTokens -> headerOf(run, judgeMost, skipped) },
            onAdmitted = onAdmitted,
        )
        return when (ended) {
            is Outcome.Failure -> ended
            is Outcome.Success -> Outcome.Success(JudgingRecord(ended.value.entries, ended.value.end))
        }
    }

    private fun judgedBeforeOf(run: JudgingRun): Outcome<List<JudgedBefore>> {
        val identity = JudgeIdentity(prompt = run.prompt.id, judge = run.judge, parameters = run.parameters)
        return when (val read: Outcome<List<EarlierJudgeRecord>> = earlierRecords.read()) {
            is Outcome.Failure -> read
            is Outcome.Success -> Outcome.Success(
                read.value
                    .flatMap { record: EarlierJudgeRecord -> record.earlierVerdictsFor(identity) }
                    .distinctBy(JudgedBefore::frame),
            )
        }
    }

    private fun headerOf(run: JudgingRun, judgeMost: RequestsAndTokens, skipped: List<JudgedBefore>): JudgeHeader =
        JudgeHeader(
            judge = run.judge,
            prompt = run.prompt.id,
            start = clock.instant(),
            parameters = run.parameters,
            judgeCap = run.ledger.cap,
            judgeMost = judgeMost,
            skipped = skipped,
        )

    private fun requestOn(run: JudgingRun, sharing: List<GatedDraft.Passed>): RunRequest<ModelVerdict, JudgeEntry> {
        val prompt: String = run.prompt.render(sharing.first().row)
        val verdictRequest = VerdictRequest(model = run.judge, prompt = prompt, parameters = run.parameters)
        return RunRequest(
            call = ModelCall(
                model = run.judge,
                prompt = PromptBytes.of(prompt),
                maxOutputTokens = run.parameters.maxCompletionTokens,
            ),
            send = { limits: ModelLimits -> model.verdictOn(verdictRequest, limits) },
            entriesOf = { answer: Outcome<ModelVerdict>, latency: Duration ->
                sharing.map { gated: GatedDraft.Passed -> JudgeEntry.Judged(gated.draft, answer, latency) }
            },
        )
    }
}
