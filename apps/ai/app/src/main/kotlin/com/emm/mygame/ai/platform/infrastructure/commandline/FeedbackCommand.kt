package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.contentreview.domain.Completeness
import com.emm.mygame.ai.contentreview.domain.RunHeader
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.SpendLedger
import com.emm.mygame.ai.sentencefeedback.application.RunSentenceFeedback
import com.emm.mygame.ai.sentencefeedback.application.SentenceFeedbackRun
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackCandidate
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackDataset
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackPrompt
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackRecord
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackReport
import com.emm.mygame.ai.sentencefeedback.infrastructure.FeedbackDatasetReader
import com.emm.mygame.ai.sentencefeedback.infrastructure.FeedbackPromptReader
import java.io.PrintStream

private const val EXIT_COMPLETE: Int = 0
private const val EXIT_NOT_COMPLETE: Int = 1

class FeedbackCommand(
    private val prompts: FeedbackPromptReader,
    private val datasets: FeedbackDatasetReader,
    private val feedback: RunSentenceFeedback,
    private val waits: RunWaits,
    private val output: PrintStream,
    private val errors: PrintStream,
) : Command {
    override fun run(arguments: List<String>): Int = when (val read: RunArguments.Read = RunArguments.read(arguments)) {
        is RunArguments.Read.Refused -> refuse(read.reason)
        is RunArguments.Read.Accepted -> runOn(read.arguments)
    }

    private fun runOn(arguments: RunArguments): Int {
        val prompt: FeedbackPrompt = when (val read: Outcome<FeedbackPrompt> = prompts.read(arguments.prompt)) {
            is Outcome.Failure -> return failed(read.failure)
            is Outcome.Success -> read.value
        }
        val dataset: FeedbackDataset = when (val read: Outcome<FeedbackDataset> = datasets.read(arguments.dataset)) {
            is Outcome.Failure -> return failed(read.failure)
            is Outcome.Success -> read.value
        }
        val run = SentenceFeedbackRun(
            candidate = FeedbackCandidate(model = arguments.model, prompt = prompt, parameters = arguments.parameters),
            dataset = dataset,
            ledger = SpendLedger(arguments.cap),
            retryCount = arguments.retryCount,
            defaultRetryWait = waits.defaultRateLimitWait,
            longestRetryWait = waits.longestWait,
        )
        return when (val executed: Outcome<FeedbackRecord> = feedback.execute(run, ::printPlan)) {
            is Outcome.Failure -> failed(executed.failure)
            is Outcome.Success -> reported(dataset, executed.value)
        }
    }

    private fun printPlan(header: RunHeader) {
        planTextOf(header.candidate, header.candidateMost, header.candidateCap).forEach(output::println)
    }

    private fun reported(dataset: FeedbackDataset, record: FeedbackRecord): Int {
        val report: FeedbackReport = when (val graded: Outcome<FeedbackReport> = FeedbackReport.of(dataset, record)) {
            is Outcome.Failure -> return failed(graded.failure)
            is Outcome.Success -> graded.value
        }
        feedbackReportTextOf(record, report).forEach(output::println)
        return if (report.completeness == Completeness.Complete) EXIT_COMPLETE else EXIT_NOT_COMPLETE
    }

    private fun refuse(reason: String): Int {
        errors.println("refusing the run: $reason")
        return EXIT_USAGE
    }

    private fun failed(failure: RunFailure): Int {
        errors.println("the run failed: $failure")
        return EXIT_NOT_COMPLETE
    }
}
