package com.emm.mygame.ai.platform.infrastructure.commandline.review

import com.emm.mygame.ai.contentreview.application.ContentReviewRun
import com.emm.mygame.ai.contentreview.application.RunContentReview
import com.emm.mygame.ai.contentreview.domain.Dataset
import com.emm.mygame.ai.contentreview.domain.Prompt
import com.emm.mygame.ai.contentreview.domain.RunRecord
import com.emm.mygame.ai.contentreview.domain.RunReport
import com.emm.mygame.ai.contentreview.infrastructure.DatasetReader
import com.emm.mygame.ai.contentreview.infrastructure.ReviewPromptReader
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
import java.io.PrintStream

class ReviewCommand(
    private val prompts: ReviewPromptReader,
    private val datasets: DatasetReader,
    private val review: RunContentReview,
    private val retryPolicyOf: (retryCount: Int) -> RetryPolicy,
    private val output: PrintStream,
    private val errors: PrintStream,
) : Command {
    override fun run(arguments: List<String>): Int =
        when (val read: Read<ReviewArguments> = ReviewArguments.read(arguments)) {
            is Read.Refused -> refuse(read.reason)
            is Read.Accepted -> runOn(read.value)
        }

    private fun runOn(arguments: ReviewArguments): Int {
        val prompt: Prompt = when (val read: Outcome<Prompt> = prompts.read(arguments.prompt)) {
            is Outcome.Failure -> return failed(read.failure)
            is Outcome.Success -> read.value
        }
        val dataset: Dataset = when (val read: Outcome<Dataset> = datasets.read(arguments.dataset)) {
            is Outcome.Failure -> return failed(read.failure)
            is Outcome.Success -> read.value
        }
        return reviewed(contentReviewRunOf(arguments, prompt, dataset))
    }

    private fun reviewed(run: ContentReviewRun): Int =
        when (val executed: Outcome<RunRecord> = review.execute(run, ::printPlan)) {
            is Outcome.Failure -> failed(executed.failure)
            is Outcome.Success -> reported(run.dataset, executed.value)
        }

    private fun printPlan(header: RunHeader) {
        planTextOf(header.candidate, header.candidateMost, header.candidateCap).forEach(output::println)
    }

    private fun reported(dataset: Dataset, record: RunRecord): Int {
        val report: RunReport = when (val graded: Outcome<RunReport> = RunReport.of(dataset, record)) {
            is Outcome.Failure -> return failed(graded.failure)
            is Outcome.Success -> graded.value
        }
        reviewReportTextOf(record.header, report).forEach(output::println)
        return exitStatusOf(report.completeness)
    }

    private fun contentReviewRunOf(arguments: ReviewArguments, prompt: Prompt, dataset: Dataset): ContentReviewRun =
        ContentReviewRun(
            candidate = arguments.model,
            prompt = prompt,
            dataset = dataset,
            parameters = arguments.parameters,
            ledger = SpendLedger(arguments.cap),
            retries = retryPolicyOf(arguments.retryCount),
        )

    private fun refuse(reason: String): Int {
        errors.println("refusing the run: $reason")
        return EXIT_USAGE
    }

    private fun failed(failure: RunFailure): Int {
        errors.println("the run failed: $failure")
        return EXIT_NOT_COMPLETE
    }
}
