package com.emm.mygame.ai.platform.infrastructure.commandline.draft

import com.emm.mygame.ai.drafting.application.DraftLaterFrames
import com.emm.mygame.ai.drafting.application.DraftingRun
import com.emm.mygame.ai.drafting.domain.Brief
import com.emm.mygame.ai.drafting.domain.BriefKey
import com.emm.mygame.ai.drafting.domain.DraftHeader
import com.emm.mygame.ai.drafting.domain.DraftPrompt
import com.emm.mygame.ai.drafting.domain.DraftRecorder
import com.emm.mygame.ai.drafting.domain.DraftingFailure
import com.emm.mygame.ai.drafting.domain.DraftingRecord
import com.emm.mygame.ai.drafting.infrastructure.DraftRecording
import com.emm.mygame.ai.platform.infrastructure.commandline.Command
import com.emm.mygame.ai.platform.infrastructure.commandline.EXIT_NOT_COMPLETE
import com.emm.mygame.ai.platform.infrastructure.commandline.EXIT_USAGE
import com.emm.mygame.ai.platform.infrastructure.commandline.Read
import com.emm.mygame.ai.platform.infrastructure.commandline.endTextOf
import com.emm.mygame.ai.platform.infrastructure.commandline.exitStatusOf
import com.emm.mygame.ai.platform.infrastructure.commandline.planTextOf
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.domain.RetryPolicy
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.SpendLedger
import java.io.PrintStream
import java.nio.file.Path

class DraftCommand(
    private val sources: DraftSources,
    private val runs: Path,
    private val draftingWith: (recordTo: Path, recorder: DraftRecorder) -> DraftLaterFrames,
    private val recording: DraftRecording,
    private val retryPolicyOf: (retryCount: Int) -> RetryPolicy,
    private val output: PrintStream,
    private val errors: PrintStream,
) : Command {
    override fun run(arguments: List<String>): Int =
        when (val read: Read<DraftArguments> = DraftArguments.read(arguments)) {
            is Read.Refused -> refuse(read.reason)
            is Read.Accepted -> draftOn(read.value)
        }

    private fun draftOn(arguments: DraftArguments): Int {
        val recorder: DraftRecorder =
            when (val opened: Outcome<DraftRecorder> = recording.to(runs, arguments.draftsTo)) {
                is Outcome.Failure -> return failed(opened.failure)
                is Outcome.Success -> opened.value
            }
        val prompt: DraftPrompt = when (val read: Outcome<DraftPrompt> = sources.prompts.read(arguments.prompt)) {
            is Outcome.Failure -> return failed(read.failure)
            is Outcome.Success -> read.value
        }
        return when (val read: Outcome<DraftingRun> = draftingRunOf(arguments, prompt)) {
            is Outcome.Failure -> failed(read.failure)
            is Outcome.Success -> executed(read.value, draftingWith(runs, recorder), arguments.draftsTo)
        }
    }

    private fun draftingRunOf(arguments: DraftArguments, prompt: DraftPrompt): Outcome<DraftingRun> =
        when (val read: Outcome<List<Brief>> = sources.briefs.read(arguments.briefs)) {
            is Outcome.Failure -> read
            is Outcome.Success -> Outcome.Success(
                DraftingRun(
                    candidate = arguments.model,
                    prompt = prompt,
                    briefs = read.value,
                    parameters = arguments.parameters,
                    ledger = SpendLedger(arguments.cap),
                    retries = retryPolicyOf(arguments.retryCount),
                ),
            )
        }

    private fun executed(run: DraftingRun, drafting: DraftLaterFrames, draftsTo: Path): Int {
        val record: DraftingRecord = when (val executed: Outcome<DraftingRecord> = drafting.execute(run, ::printPlan)) {
            is Outcome.Failure -> return notDrafted(run, executed.failure)
            is Outcome.Success -> executed.value
        }
        output.println("wrote ${record.drafts.size} drafts to $draftsTo")
        output.println(endTextOf(record.end))
        return exitStatusOf(record.end)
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

    private fun refuse(reason: String): Int {
        errors.println("refusing the draft: $reason")
        return EXIT_USAGE
    }

    private fun failed(failure: RunFailure): Int {
        errors.println("the draft failed: $failure")
        return EXIT_NOT_COMPLETE
    }
}
