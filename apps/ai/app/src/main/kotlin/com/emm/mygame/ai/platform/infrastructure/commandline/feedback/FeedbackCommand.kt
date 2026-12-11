package com.emm.mygame.ai.platform.infrastructure.commandline.feedback

import com.emm.mygame.ai.platform.infrastructure.commandline.Command
import com.emm.mygame.ai.platform.infrastructure.commandline.EXIT_NOT_COMPLETE
import com.emm.mygame.ai.platform.infrastructure.commandline.EXIT_USAGE
import com.emm.mygame.ai.platform.infrastructure.commandline.Read
import com.emm.mygame.ai.platform.infrastructure.commandline.exitStatusOf
import com.emm.mygame.ai.platform.infrastructure.commandline.planTextOf
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RetryPolicy
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.RunHeader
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

class FeedbackCommand(
    private val prompts: FeedbackPromptReader,
    private val datasets: FeedbackDatasetReader,
    private val feedback: RunSentenceFeedback,
    private val retryPolicyOf: (retryCount: Int) -> RetryPolicy,
    private val output: PrintStream,
    private val errors: PrintStream,
) : Command {
    override fun run(arguments: List<String>): Int =
        when (val read: Read<FeedbackArguments> = FeedbackArguments.read(arguments)) {
            is Read.Refused -> refuse(read.reason)
            is Read.Accepted -> runOn(read.value)
        }

    private fun runOn(arguments: FeedbackArguments): Int {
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
            retries = retryPolicyOf(arguments.retryCount),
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
        val report: FeedbackReport = FeedbackReport.of(dataset, record)
        feedbackReportTextOf(record, report).forEach(output::println)
        return exitStatusOf(report.completeness)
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
