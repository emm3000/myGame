package com.emm.mygame.ai.drafting.application

import com.emm.mygame.ai.drafting.domain.Brief
import com.emm.mygame.ai.drafting.domain.BriefKey
import com.emm.mygame.ai.drafting.domain.DraftEntry
import com.emm.mygame.ai.drafting.domain.DraftHeader
import com.emm.mygame.ai.drafting.domain.DraftModel
import com.emm.mygame.ai.drafting.domain.DraftRecorder
import com.emm.mygame.ai.drafting.domain.DraftRequest
import com.emm.mygame.ai.drafting.domain.DraftingFailure
import com.emm.mygame.ai.drafting.domain.DraftingRecord
import com.emm.mygame.ai.drafting.domain.EarlierDraftRecord
import com.emm.mygame.ai.drafting.domain.EarlierDraftRecords
import com.emm.mygame.ai.drafting.domain.ModelDrafts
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

class DraftLaterFrames(
    private val limits: LimitTable,
    private val clock: InstantSource,
    private val model: DraftModel,
    private val wait: Wait,
    private val recorder: DraftRecorder,
    private val earlierRecords: EarlierDraftRecords,
) {
    fun execute(run: DraftingRun, onAdmitted: (DraftHeader) -> Unit): Outcome<DraftingRecord> {
        val drafted: Set<BriefKey> = when (val read: Outcome<Set<BriefKey>> = draftedBefore(run)) {
            is Outcome.Failure -> return read
            is Outcome.Success -> read.value
        }
        val skipped: List<BriefKey> = run.briefs.map(Brief::key).filter { key: BriefKey -> key in drafted }
        val toSend: List<Brief> = run.briefs.filter { brief: Brief -> brief.key !in drafted }
        if (toSend.isEmpty()) return Outcome.Failure(DraftingFailure.NoBriefLeft(skipped))
        val bounded: BoundedRun<DraftHeader, DraftEntry> =
            BoundedRun(limits, clock, wait, model.vendor, recorder, StoppingAnswer.Dropped)
        val ended: Outcome<RunEnded<DraftHeader, DraftEntry>> = bounded.execute(
            ledger = run.ledger,
            retries = run.retries,
            requests = toSend.map { brief: Brief -> requestOn(run, brief) },
            unsentEntries = emptyList(),
            headerOf = { candidateMost: RequestsAndTokens -> headerOf(run, candidateMost, skipped) },
            onAdmitted = onAdmitted,
        )
        return when (ended) {
            is Outcome.Failure -> ended
            is Outcome.Success -> Outcome.Success(DraftingRecord(ended.value.entries, ended.value.end))
        }
    }

    private fun draftedBefore(run: DraftingRun): Outcome<Set<BriefKey>> =
        when (val read: Outcome<List<EarlierDraftRecord>> = earlierRecords.read()) {
            is Outcome.Failure -> read
            is Outcome.Success -> Outcome.Success(
                read.value
                    .flatMap { record: EarlierDraftRecord -> record.draftedFor(run.prompt.id, run.candidate) }
                    .toSet(),
            )
        }

    private fun headerOf(run: DraftingRun, candidateMost: RequestsAndTokens, skipped: List<BriefKey>): DraftHeader =
        DraftHeader(
            candidate = run.candidate,
            prompt = run.prompt.id,
            start = clock.instant(),
            parameters = run.parameters,
            candidateCap = run.ledger.cap,
            candidateMost = candidateMost,
            skipped = skipped,
        )

    private fun requestOn(run: DraftingRun, brief: Brief): RunRequest<ModelDrafts, DraftEntry> {
        val prompt: String = run.prompt.render(brief)
        val draftRequest = DraftRequest(model = run.candidate, prompt = prompt, parameters = run.parameters)
        return RunRequest(
            call = ModelCall(
                model = run.candidate,
                prompt = PromptBytes.of(prompt),
                maxOutputTokens = run.parameters.maxOutputTokens,
            ),
            send = { _: ModelLimits -> model.draftsOn(draftRequest) },
            entriesOf = { answer: Outcome<ModelDrafts>, latency: Duration ->
                listOf(DraftEntry(brief.key, answer, latency))
            },
        )
    }
}
