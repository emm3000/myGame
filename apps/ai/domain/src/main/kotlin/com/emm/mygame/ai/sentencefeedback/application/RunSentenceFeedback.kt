package com.emm.mygame.ai.sentencefeedback.application

import com.emm.mygame.ai.contentreview.domain.RunEnd
import com.emm.mygame.ai.contentreview.domain.RunHeader
import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.ModelCall
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestLoop
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.RunPlan
import com.emm.mygame.ai.run.domain.TimedAnswer
import com.emm.mygame.ai.run.domain.Wait
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackCandidate
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackEntry
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackExample
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackRecord
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackRecorder
import com.emm.mygame.ai.sentencefeedback.domain.ModelFeedback
import java.time.InstantSource

class RunSentenceFeedback(
    private val limits: LimitTable,
    private val clock: InstantSource,
    private val answering: AnswerSentence,
    private val wait: Wait,
    private val recorder: FeedbackRecorder,
) {
    fun execute(run: SentenceFeedbackRun, onAdmitted: (RunHeader) -> Unit): Outcome<FeedbackRecord> {
        val plan = RunPlan(
            candidateCalls = run.dataset.examples.map { example: FeedbackExample ->
                run.candidate.callOn(example.sentence)
            },
            retryCount = run.retryCount,
            candidateCap = run.ledger.cap,
        )
        val candidateMost: RequestsAndTokens = when (val admitted = plan.admit(limits, answering.vendor)) {
            is Outcome.Failure -> return admitted
            is Outcome.Success -> admitted.value
        }
        val header: RunHeader = headerOf(run, candidateMost)
        onAdmitted(header)
        val recordedHeader: Outcome<Unit> = recorder.recordHeader(header)
        if (recordedHeader is Outcome.Failure) return recordedHeader
        return entriesRecorded(run, header)
    }

    private fun entriesRecorded(run: SentenceFeedbackRun, header: RunHeader): Outcome<FeedbackRecord> {
        val loop: RequestLoop = loopOf(run)
        val entries: MutableList<FeedbackEntry> = mutableListOf()
        for (example: FeedbackExample in run.dataset.examples) {
            val entry: FeedbackEntry = when (val answered = entryOn(example, run.candidate, loop)) {
                is Outcome.Failure -> return ended(FeedbackRecord(header, entries, RunEnd.Stopped(answered.failure)))
                is Outcome.Success -> answered.value
            }
            val recordedEntry: Outcome<Unit> = recorder.recordEntry(entry)
            if (recordedEntry is Outcome.Failure) return recordedEntry
            entries += entry
        }
        return ended(FeedbackRecord(header, entries, RunEnd.Complete))
    }

    private fun ended(record: FeedbackRecord): Outcome<FeedbackRecord> {
        val recordedEnd: Outcome<Unit> = recorder.recordEnd(record.end)
        return if (recordedEnd is Outcome.Failure) recordedEnd else Outcome.Success(record)
    }

    private fun headerOf(run: SentenceFeedbackRun, candidateMost: RequestsAndTokens): RunHeader = RunHeader(
        candidate = run.candidate.model,
        prompt = run.candidate.prompt.id,
        start = clock.instant(),
        dataset = run.dataset.id,
        parameters = run.candidate.parameters,
        candidateCap = run.ledger.cap,
        candidateMost = candidateMost,
    )

    private fun entryOn(
        example: FeedbackExample,
        candidate: FeedbackCandidate,
        loop: RequestLoop,
    ): Outcome<FeedbackEntry> {
        val call: ModelCall = candidate.callOn(example.sentence)
        val answered: TimedAnswer<ModelFeedback> =
            when (val sent = loop.answerOn(call) { answering.execute(candidate, example.sentence) }) {
                is Outcome.Failure -> return sent
                is Outcome.Success -> sent.value
            }
        val stop: RunFailure? = answered.stoppingFailure
        if (stop != null) return Outcome.Failure(stop)
        return Outcome.Success(FeedbackEntry(example.id, answered.answer, answered.latency))
    }

    private fun loopOf(run: SentenceFeedbackRun): RequestLoop = RequestLoop(
        row = limits.models.getValue(run.candidate.model),
        ledger = run.ledger,
        retryCount = run.retryCount,
        defaultRetryWait = run.defaultRetryWait,
        longestRetryWait = run.longestRetryWait,
        clock = clock,
        wait = wait,
    )
}
