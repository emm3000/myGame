package com.emm.mygame.ai.drafting.application

import com.emm.mygame.ai.drafting.domain.Brief
import com.emm.mygame.ai.drafting.domain.BriefKey
import com.emm.mygame.ai.drafting.domain.DraftEntry
import com.emm.mygame.ai.drafting.domain.DraftHeader
import com.emm.mygame.ai.drafting.domain.DraftModel
import com.emm.mygame.ai.drafting.domain.DraftRecorder
import com.emm.mygame.ai.drafting.domain.DraftRequest
import com.emm.mygame.ai.drafting.domain.DraftingFailure
import com.emm.mygame.ai.drafting.domain.DraftingRunEnd
import com.emm.mygame.ai.drafting.domain.ModelDrafts
import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.MinutePacer
import com.emm.mygame.ai.run.domain.ModelCall
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptBytes
import com.emm.mygame.ai.run.domain.RequestEnd
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.RunPlan
import com.emm.mygame.ai.run.domain.SpendLedger
import com.emm.mygame.ai.run.domain.Vendor
import com.emm.mygame.ai.run.domain.Wait
import java.time.Duration
import java.time.Instant
import java.time.InstantSource

class DraftLaterFrames(
    private val limits: LimitTable,
    private val clock: InstantSource,
    private val model: DraftModel,
    private val wait: Wait,
    private val recorder: DraftRecorder,
) {
    fun execute(run: DraftingRun): Outcome<DraftingRunEnd> {
        val skipped: List<BriefKey> = run.briefs.map(Brief::key).filter { key: BriefKey -> key in run.drafted }
        val toSend: List<Brief> = run.briefs.filter { brief: Brief -> brief.key !in run.drafted }
        if (toSend.isEmpty()) return Outcome.Failure(DraftingFailure.NoBriefLeft(skipped))
        return planned(run, toSend, skipped)
    }

    private fun planned(run: DraftingRun, toSend: List<Brief>, skipped: List<BriefKey>): Outcome<DraftingRunEnd> {
        val requests: List<BriefRequest> = toSend.map { brief: Brief -> requestOn(run, brief) }
        val plan = RunPlan(
            candidateCalls = requests.map(BriefRequest::call),
            retryCount = run.retryCount,
            candidateCap = run.ledger.cap,
            judge = null,
        )
        val candidateMost: RequestsAndTokens = when (val admitted = mostAdmitted(plan, run.candidate)) {
            is Outcome.Failure -> return admitted
            is Outcome.Success -> admitted.value
        }
        val recordedHeader: Outcome<Unit> = recorder.recordHeader(headerOf(run, candidateMost, skipped))
        if (recordedHeader is Outcome.Failure) return recordedHeader
        return entriesRecorded(run, requests)
    }

    private fun mostAdmitted(plan: RunPlan, candidate: ModelId): Outcome<RequestsAndTokens> {
        val most: RequestsAndTokens = when (val admitted = plan.admit(limits)) {
            is Outcome.Failure -> return admitted
            is Outcome.Success -> admitted.value.getValue(candidate)
        }
        val vendor: Vendor = limits.models.getValue(candidate).vendor
        val isWired: Boolean = vendor == model.vendor
        return if (isWired) Outcome.Success(most) else Outcome.Failure(RunFailure.VendorNotWired(candidate, vendor))
    }

    private fun entriesRecorded(run: DraftingRun, requests: List<BriefRequest>): Outcome<DraftingRunEnd> {
        val answers = BriefAnswers(run = run, row = limits.models.getValue(run.candidate))
        for (request: BriefRequest in requests) {
            val entry: DraftEntry = when (val answered = answers.entryOn(request)) {
                is Outcome.Failure -> return ended(DraftingRunEnd.Stopped(answered.failure))
                is Outcome.Success -> answered.value
            }
            val recordedEntry: Outcome<Unit> = recorder.recordEntry(entry)
            if (recordedEntry is Outcome.Failure) return recordedEntry
        }
        return ended(DraftingRunEnd.Complete)
    }

    private fun ended(end: DraftingRunEnd): Outcome<DraftingRunEnd> {
        val recordedEnd: Outcome<Unit> = recorder.recordEnd(end)
        return if (recordedEnd is Outcome.Failure) recordedEnd else Outcome.Success(end)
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

    private inner class BriefAnswers(private val run: DraftingRun, private val row: ModelLimits) {
        private val pacer: MinutePacer = MinutePacer(row = row, clock = clock)

        fun entryOn(request: BriefRequest): Outcome<DraftEntry> {
            var retriesLeft: Int = run.retryCount
            while (true) {
                val entry: DraftEntry = when (val attempted = attemptOn(request)) {
                    is Outcome.Failure -> return attempted
                    is Outcome.Success -> attempted.value
                }
                val retry: AfterAnswer.RetryAfter = when (val next: AfterAnswer = afterAnswer(entry, run)) {
                    is AfterAnswer.Done -> return next.outcome
                    is AfterAnswer.RetryAfter -> next
                }
                if (retriesLeft == 0) return Outcome.Failure(RunFailure.RetriesSpent(run.retryCount, retry.failure))
                retriesLeft -= 1
                wait.until(clock.instant().plus(retry.wait))
            }
        }

        private fun attemptOn(request: BriefRequest): Outcome<DraftEntry> {
            val reservation: SpendLedger.Reservation = when (val reserved = run.ledger.reserve(mostTokensOf(request))) {
                is Outcome.Failure -> return reserved
                is Outcome.Success -> reserved.value
            }
            val sendAt: Instant = when (val booked = pacer.book(request.call)) {
                is Outcome.Failure -> return booked
                is Outcome.Success -> booked.value
            }
            return answeredUnder(reservation, sendAt, request)
        }

        private fun answeredUnder(
            reservation: SpendLedger.Reservation,
            sendAt: Instant,
            request: BriefRequest,
        ): Outcome<DraftEntry> {
            wait.until(sendAt)
            val sentAt: Instant = clock.instant()
            val answer: Outcome<ModelDrafts> = model.draftsOn(request.request)
            val latency: Duration = Duration.between(sentAt, clock.instant())
            val settled: Outcome<Unit> = reservation.settle(usageOf(answer))
            val entry = DraftEntry(brief = request.brief, answer = answer, latency = latency)
            return if (settled is Outcome.Failure) settled else Outcome.Success(entry)
        }

        private fun mostTokensOf(request: BriefRequest): Long = row.mostOf(request.call).tokens
    }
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

private fun usageOf(answer: Outcome<ModelDrafts>): RequestEnd = when (answer) {
    is Outcome.Success -> answer.value.usage
    is Outcome.Failure -> (answer.failure as? RunFailure.WithUsage)?.usage ?: RequestEnd.NoUsage
}

private sealed interface AfterAnswer {
    data class Done(val outcome: Outcome<DraftEntry>) : AfterAnswer

    data class RetryAfter(val wait: Duration, val failure: RunFailure) : AfterAnswer
}

private fun afterAnswer(entry: DraftEntry, run: DraftingRun): AfterAnswer = when (val answer = entry.answer) {
    is Outcome.Success -> AfterAnswer.Done(Outcome.Success(entry))
    is Outcome.Failure -> afterFailure(entry, answer.failure, run)
}

private fun afterFailure(entry: DraftEntry, failure: RunFailure, run: DraftingRun): AfterAnswer = when (failure) {
    is RunFailure.AnswerOffSchema -> AfterAnswer.Done(Outcome.Success(entry))
    is RunFailure.ModelUnreachable -> AfterAnswer.RetryAfter(wait = Duration.ZERO, failure = failure)
    is RunFailure.RateLimited -> afterRateLimit(failure, run)
    is RunFailure.ModelNotInLimitTable,
    is RunFailure.JudgeIsCandidate,
    is RunFailure.VendorNotWired,
    is RunFailure.RequestOverMinuteLimit,
    is RunFailure.CapOverDayLimit,
    is RunFailure.OverCap,
    RunFailure.CountOverflows,
    is RunFailure.CapReached,
    is RunFailure.UsageAboveReservation,
    RunFailure.ReservationAlreadySettled,
    is RunFailure.StaleLimits,
    is RunFailure.LimitHeaderUnreadable,
    is RunFailure.KeyMissing,
    is RunFailure.ServedOtherModel,
    is RunFailure.ModelGone,
    is RunFailure.RequestRejected,
    is RunFailure.RetryWaitPastLongest,
    is RunFailure.RetriesSpent,
    is RunFailure.FeatureFailure,
    -> AfterAnswer.Done(Outcome.Failure(failure))
}

private fun afterRateLimit(rateLimited: RunFailure.RateLimited, run: DraftingRun): AfterAnswer {
    val wait: Duration = rateLimited.retryAfter ?: run.defaultRetryWait
    if (wait > run.longestRetryWait) {
        val pastLongest = RunFailure.RetryWaitPastLongest(rateLimited.model, wait, run.longestRetryWait)
        return AfterAnswer.Done(Outcome.Failure(pastLongest))
    }
    return AfterAnswer.RetryAfter(wait = wait, failure = rateLimited)
}
