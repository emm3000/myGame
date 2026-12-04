package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.contentreview.application.ContentReviewRun
import com.emm.mygame.ai.contentreview.application.RunContentReview
import com.emm.mygame.ai.contentreview.domain.Completeness
import com.emm.mygame.ai.contentreview.domain.Dataset
import com.emm.mygame.ai.contentreview.domain.Prompt
import com.emm.mygame.ai.contentreview.domain.RunEnd
import com.emm.mygame.ai.contentreview.domain.RunRecord
import com.emm.mygame.ai.contentreview.domain.RunRecorder
import com.emm.mygame.ai.contentreview.domain.RunReport
import com.emm.mygame.ai.contentreview.infrastructure.DatasetReader
import com.emm.mygame.ai.contentreview.infrastructure.PromptReader
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.SpendLedger
import java.io.PrintStream
import java.nio.file.Path

private const val EXIT_COMPLETE: Int = 0
private const val EXIT_NOT_COMPLETE: Int = 1

class RunCommand(
    private val prompts: PromptReader,
    private val datasets: DatasetReader,
    private val recorderTo: (Path) -> RunRecorder,
    private val reviewRecordedBy: (RunRecorder) -> RunContentReview,
    private val waits: RunWaits,
    private val output: PrintStream,
    private val errors: PrintStream,
) : Command {
    override fun run(arguments: List<String>): Int = when (val read: RunArguments.Read = RunArguments.read(arguments)) {
        is RunArguments.Read.Refused -> refuse(read.reason)
        is RunArguments.Read.Accepted -> runOn(read.arguments)
    }

    private fun runOn(arguments: RunArguments): Int {
        val prompt: Prompt = when (val read: Outcome<Prompt> = prompts.read(arguments.prompt)) {
            is Outcome.Failure -> return failed(read.failure)
            is Outcome.Success -> read.value
        }
        val dataset: Dataset = when (val read: Outcome<Dataset> = datasets.read(arguments.dataset)) {
            is Outcome.Failure -> return failed(read.failure)
            is Outcome.Success -> read.value
        }
        return reviewed(contentReviewRunOf(arguments, prompt, dataset), arguments.recordTo)
    }

    private fun reviewed(run: ContentReviewRun, recordTo: Path): Int {
        val recorder = ReportingRecorder(recorderTo(recordTo), output)
        val end: RunEnd = when (val executed: Outcome<RunEnd> = reviewRecordedBy(recorder).execute(run)) {
            is Outcome.Failure -> return failed(executed.failure)
            is Outcome.Success -> executed.value
        }
        return when (val recorded: Outcome<RunRecord> = recorder.recordEndedBy(end)) {
            is Outcome.Failure -> failed(recorded.failure)
            is Outcome.Success -> reported(run.dataset, recorded.value)
        }
    }

    private fun reported(dataset: Dataset, record: RunRecord): Int {
        val report: RunReport = when (val graded: Outcome<RunReport> = RunReport.of(dataset, record)) {
            is Outcome.Failure -> return failed(graded.failure)
            is Outcome.Success -> graded.value
        }
        reportTextOf(record.header, report).forEach(output::println)
        return if (report.completeness == Completeness.Complete) EXIT_COMPLETE else EXIT_NOT_COMPLETE
    }

    private fun contentReviewRunOf(arguments: RunArguments, prompt: Prompt, dataset: Dataset): ContentReviewRun =
        ContentReviewRun(
            candidate = arguments.model,
            prompt = prompt,
            dataset = dataset,
            parameters = arguments.parameters,
            ledger = SpendLedger(arguments.cap),
            retryCount = arguments.retryCount,
            defaultRetryWait = waits.defaultRateLimitWait,
            longestRetryWait = waits.longestWait,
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
