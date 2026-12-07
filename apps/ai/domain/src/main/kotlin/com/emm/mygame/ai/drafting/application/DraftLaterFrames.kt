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
import com.emm.mygame.ai.drafting.domain.DraftingRunEnd
import com.emm.mygame.ai.drafting.domain.ModelDrafts
import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.ModelCall
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptBytes
import com.emm.mygame.ai.run.domain.RequestLoop
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.RunPlan
import com.emm.mygame.ai.run.domain.TimedAnswer
import com.emm.mygame.ai.run.domain.Wait
import java.time.InstantSource

class DraftLaterFrames(
    private val limits: LimitTable,
    private val clock: InstantSource,
    private val model: DraftModel,
    private val wait: Wait,
    private val recorder: DraftRecorder,
) {
    fun execute(run: DraftingRun, onAdmitted: (DraftHeader) -> Unit): Outcome<DraftingRecord> {
        val skipped: List<BriefKey> = run.briefs.map(Brief::key).filter { key: BriefKey -> key in run.drafted }
        val toSend: List<Brief> = run.briefs.filter { brief: Brief -> brief.key !in run.drafted }
        if (toSend.isEmpty()) return Outcome.Failure(DraftingFailure.NoBriefLeft(skipped))
        return planned(run, toSend, skipped, onAdmitted)
    }

    private fun planned(
        run: DraftingRun,
        toSend: List<Brief>,
        skipped: List<BriefKey>,
        onAdmitted: (DraftHeader) -> Unit,
    ): Outcome<DraftingRecord> {
        val requests: List<BriefRequest> = toSend.map { brief: Brief -> requestOn(run, brief) }
        val plan = RunPlan(
            candidateCalls = requests.map(BriefRequest::call),
            retryCount = run.retryCount,
            candidateCap = run.ledger.cap,
        )
        val candidateMost: RequestsAndTokens = when (val admitted = plan.admit(limits, model.vendor)) {
            is Outcome.Failure -> return admitted
            is Outcome.Success -> admitted.value
        }
        val header: DraftHeader = headerOf(run, candidateMost, skipped)
        onAdmitted(header)
        val recordedHeader: Outcome<Unit> = recorder.recordHeader(header)
        if (recordedHeader is Outcome.Failure) return recordedHeader
        return entriesRecorded(run, requests)
    }

    private fun entriesRecorded(run: DraftingRun, requests: List<BriefRequest>): Outcome<DraftingRecord> {
        val loop: RequestLoop = loopOf(run)
        val entries: MutableList<DraftEntry> = mutableListOf()
        for (request: BriefRequest in requests) {
            val entry: DraftEntry = when (val answered = entryOn(request, loop)) {
                is Outcome.Failure -> return ended(DraftingRecord(entries, DraftingRunEnd.Stopped(answered.failure)))
                is Outcome.Success -> answered.value
            }
            val recordedEntry: Outcome<Unit> = recorder.recordEntry(entry)
            if (recordedEntry is Outcome.Failure) return recordedEntry
            entries += entry
        }
        return ended(DraftingRecord(entries, DraftingRunEnd.Complete))
    }

    private fun ended(record: DraftingRecord): Outcome<DraftingRecord> {
        val recordedEnd: Outcome<Unit> = recorder.recordEnd(record.end)
        return if (recordedEnd is Outcome.Failure) recordedEnd else Outcome.Success(record)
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

    private fun entryOn(request: BriefRequest, loop: RequestLoop): Outcome<DraftEntry> {
        val answered: TimedAnswer<ModelDrafts> =
            when (val sent = loop.answerOn(request.call) { model.draftsOn(request.request) }) {
                is Outcome.Failure -> return sent
                is Outcome.Success -> sent.value
            }
        val stop: RunFailure? = answered.stoppingFailure
        if (stop != null) return Outcome.Failure(stop)
        return Outcome.Success(DraftEntry(request.brief, answered.answer, answered.latency))
    }

    private fun loopOf(run: DraftingRun): RequestLoop = RequestLoop(
        row = limits.models.getValue(run.candidate),
        ledger = run.ledger,
        retryCount = run.retryCount,
        defaultRetryWait = run.defaultRetryWait,
        longestRetryWait = run.longestRetryWait,
        clock = clock,
        wait = wait,
    )
}

private data class BriefRequest(val brief: BriefKey, val request: DraftRequest, val call: ModelCall)

private fun requestOn(run: DraftingRun, brief: Brief): BriefRequest {
    val prompt: String = run.prompt.render(brief)
    return BriefRequest(
        brief = brief.key,
        request = DraftRequest(model = run.candidate, prompt = prompt, parameters = run.parameters),
        call = ModelCall(
            model = run.candidate,
            prompt = PromptBytes.of(prompt),
            maxOutputTokens = run.parameters.maxOutputTokens,
        ),
    )
}
