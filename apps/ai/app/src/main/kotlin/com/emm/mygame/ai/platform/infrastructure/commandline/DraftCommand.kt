package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.contentreview.domain.PromptId
import com.emm.mygame.ai.drafting.application.DraftLaterFrames
import com.emm.mygame.ai.drafting.application.DraftingRun
import com.emm.mygame.ai.drafting.domain.Brief
import com.emm.mygame.ai.drafting.domain.BriefKey
import com.emm.mygame.ai.drafting.domain.DraftPrompt
import com.emm.mygame.ai.drafting.domain.DraftHeader
import com.emm.mygame.ai.drafting.domain.DraftRecorder
import com.emm.mygame.ai.drafting.domain.DraftingFailure
import com.emm.mygame.ai.drafting.domain.DraftingRecord
import com.emm.mygame.ai.drafting.domain.DraftingRunEnd
import com.emm.mygame.ai.drafting.infrastructure.DraftRecording
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.SpendLedger
import java.io.PrintStream
import java.nio.file.Files
import java.nio.file.Path

private const val EXIT_COMPLETE: Int = 0
private const val EXIT_NOT_COMPLETE: Int = 1

class DraftCommand(
    private val sources: DraftSources,
    private val runs: Path,
    private val draftingWith: (DraftRecorder) -> DraftLaterFrames,
    private val recording: DraftRecording,
    private val waits: RunWaits,
    private val output: PrintStream,
    private val errors: PrintStream,
) : Command {
    override fun run(arguments: List<String>): Int =
        when (val read: DraftArguments.Read = DraftArguments.read(arguments)) {
            is DraftArguments.Read.Refused -> refuse(read.reason)
            is DraftArguments.Read.Accepted -> draftOn(read.arguments)
        }

    private fun draftOn(arguments: DraftArguments): Int {
        if (Files.exists(arguments.draftsTo)) {
            return failed(DraftingFailure.DraftsUnwritable(arguments.draftsTo.toString(), "already exists"))
        }
        val prompt: DraftPrompt = when (val read: Outcome<DraftPrompt> = sources.prompts.read(arguments.prompt)) {
            is Outcome.Failure -> return failed(read.failure)
            is Outcome.Success -> read.value
        }
        return when (val read: Outcome<DraftingRun> = draftingRunOf(arguments, prompt)) {
            is Outcome.Failure -> failed(read.failure)
            is Outcome.Success -> executed(read.value, arguments.draftsTo)
        }
    }

    private fun draftingRunOf(arguments: DraftArguments, prompt: DraftPrompt): Outcome<DraftingRun> {
        val briefs: List<Brief> = when (val read: Outcome<List<Brief>> = sources.briefs.read(arguments.briefs)) {
            is Outcome.Failure -> return read
            is Outcome.Success -> read.value
        }
        val draftedBefore: Outcome<Set<BriefKey>> =
            sources.drafted.read(runs, arguments.prompt, arguments.model)
        return when (draftedBefore) {
            is Outcome.Failure -> draftedBefore
            is Outcome.Success -> Outcome.Success(
                DraftingRun(
                    candidate = arguments.model,
                    prompt = prompt,
                    briefs = briefs,
                    drafted = draftedBefore.value,
                    parameters = arguments.parameters,
                    ledger = SpendLedger(arguments.cap),
                    retryCount = arguments.retryCount,
                    defaultRetryWait = waits.defaultRateLimitWait,
                    longestRetryWait = waits.longestWait,
                ),
            )
        }
    }

    private fun executed(run: DraftingRun, draftsTo: Path): Int {
        val drafting: DraftLaterFrames = draftingWith(recording.to(runs, draftsTo))
        val record: DraftingRecord = when (val executed: Outcome<DraftingRecord> = drafting.execute(run, ::printPlan)) {
            is Outcome.Failure -> return notDrafted(run, executed.failure)
            is Outcome.Success -> executed.value
        }
        output.println("wrote ${record.drafts.size} drafts to $draftsTo")
        return ended(record.end)
    }

    private fun notDrafted(run: DraftingRun, failure: RunFailure): Int {
        if (failure is DraftingFailure.NoBriefLeft) printSkipped(failure.skipped, run.prompt.id, run.candidate)
        return failed(failure)
    }

    private fun printPlan(header: DraftHeader) {
        printSkipped(header.skipped, header.prompt, header.candidate)
        planTextOf(header.candidate, header.candidateMost, header.candidateCap).forEach(output::println)
    }

    private fun printSkipped(skipped: List<BriefKey>, prompt: PromptId, candidate: ModelId) {
        skipped.forEach { key: BriefKey ->
            output.println(
                "skipped ${key.wordId} for ${key.fromLessonId}: drafted before " +
                    "with ${prompt.value} on ${candidate.value}",
            )
        }
    }

    private fun ended(end: DraftingRunEnd): Int = when (end) {
        DraftingRunEnd.Complete -> {
            output.println("complete")
            EXIT_COMPLETE
        }
        is DraftingRunEnd.Stopped -> {
            output.println("stopped by ${end.failure}")
            EXIT_NOT_COMPLETE
        }
    }

    private fun refuse(reason: String): Int {
        errors.println("refusing the draft: $reason")
        return EXIT_USAGE
    }

    private fun failed(failure: RunFailure): Int {
        errors.println("the draft failed: $failure")
        return EXIT_NOT_COMPLETE
    }
}
