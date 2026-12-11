package com.emm.mygame.ai.sentencefeedback.application

import com.emm.mygame.ai.run.application.BoundedRun
import com.emm.mygame.ai.run.application.RunEnded
import com.emm.mygame.ai.run.application.RunRequest
import com.emm.mygame.ai.run.application.StoppingAnswer
import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunHeader
import com.emm.mygame.ai.run.domain.Wait
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackEntry
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackExample
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackRecord
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackRecorder
import com.emm.mygame.ai.sentencefeedback.domain.ModelFeedback
import java.time.Duration
import java.time.InstantSource

class RunSentenceFeedback(
    private val limits: LimitTable,
    private val clock: InstantSource,
    private val answering: AnswerSentence,
    private val wait: Wait,
    private val recorder: FeedbackRecorder,
) {
    fun execute(run: SentenceFeedbackRun, onAdmitted: (RunHeader) -> Unit): Outcome<FeedbackRecord> {
        val bounded: BoundedRun<RunHeader, FeedbackEntry> =
            BoundedRun(limits, clock, wait, answering.vendor, recorder, StoppingAnswer.Dropped)
        val ended: Outcome<RunEnded<RunHeader, FeedbackEntry>> = bounded.execute(
            ledger = run.ledger,
            retries = run.retries,
            requests = run.dataset.examples.map { example: FeedbackExample -> requestOn(run, example) },
            unsentEntries = emptyList(),
            headerOf = { candidateMost: RequestsAndTokens -> headerOf(run, candidateMost) },
            onAdmitted = onAdmitted,
        )
        return when (ended) {
            is Outcome.Failure -> ended
            is Outcome.Success ->
                Outcome.Success(FeedbackRecord(ended.value.header, ended.value.entries, ended.value.end))
        }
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

    private fun requestOn(
        run: SentenceFeedbackRun,
        example: FeedbackExample,
    ): RunRequest<ModelFeedback, FeedbackEntry> = RunRequest(
        call = run.candidate.callOn(example.sentence),
        send = { limits: ModelLimits -> answering.execute(run.candidate, example.sentence, limits) },
        entriesOf = { answer: Outcome<ModelFeedback>, latency: Duration ->
            listOf(FeedbackEntry(example.id, answer, latency))
        },
    )
}
