package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.contentreview.domain.Prompt
import com.emm.mygame.ai.drafting.application.JudgeGatedDrafts
import com.emm.mygame.ai.drafting.application.JudgingRun
import com.emm.mygame.ai.drafting.domain.DraftingFailure
import com.emm.mygame.ai.drafting.domain.DraftingRunEnd
import com.emm.mygame.ai.drafting.domain.GatedDraft
import com.emm.mygame.ai.drafting.domain.JudgeHeader
import com.emm.mygame.ai.drafting.domain.JudgedBefore
import com.emm.mygame.ai.drafting.domain.JudgingRecord
import com.emm.mygame.ai.drafting.infrastructure.DraftsFile
import com.emm.mygame.ai.drafting.infrastructure.JudgeIdentity
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.SpendLedger
import java.io.PrintStream
import java.nio.file.Files
import java.nio.file.Path

private const val EXIT_COMPLETE: Int = 0
private const val EXIT_NOT_COMPLETE: Int = 1

class JudgeCommand(
    private val sources: JudgeSources,
    private val judgingTo: (Path) -> JudgeGatedDrafts,
    private val keptFile: DraftsFile,
    private val waits: RunWaits,
    private val output: PrintStream,
    private val errors: PrintStream,
) : Command {
    override fun run(arguments: List<String>): Int =
        when (val read: JudgeArguments.Read = JudgeArguments.read(arguments)) {
            is JudgeArguments.Read.Refused -> refuse(read.reason)
            is JudgeArguments.Read.Accepted -> judgeOn(read.arguments)
        }

    private fun judgeOn(arguments: JudgeArguments): Int {
        if (Files.exists(arguments.keptTo)) {
            return failed(DraftingFailure.DraftsUnwritable(arguments.keptTo.toString(), "already exists"))
        }
        val prompt: Prompt = when (val read: Outcome<Prompt> = sources.prompts.read(arguments.prompt)) {
            is Outcome.Failure -> return failed(read.failure)
            is Outcome.Success -> read.value
        }
        return when (val read: Outcome<JudgingRun> = judgingRunOf(arguments, prompt)) {
            is Outcome.Failure -> failed(read.failure)
            is Outcome.Success -> executed(read.value, arguments)
        }
    }

    private fun judgingRunOf(arguments: JudgeArguments, prompt: Prompt): Outcome<JudgingRun> {
        val gated: List<GatedDraft> = when (val read = sources.gatedDrafts.read(arguments.rows)) {
            is Outcome.Failure -> return read
            is Outcome.Success -> read.value
        }
        val identity = JudgeIdentity(
            prompt = arguments.prompt,
            judge = arguments.model,
            parameters = arguments.parameters,
        )
        val judgedBefore: List<JudgedBefore> = when (val read = sources.judged.read(arguments.recordTo, identity)) {
            is Outcome.Failure -> return read
            is Outcome.Success -> read.value
        }
        val run = JudgingRun(
            judge = arguments.model,
            prompt = prompt,
            gatedDrafts = gated,
            judgedBefore = judgedBefore,
            parameters = arguments.parameters,
            ledger = SpendLedger(arguments.cap),
            retryCount = arguments.retryCount,
            defaultRetryWait = waits.defaultRateLimitWait,
            longestRetryWait = waits.longestWait,
        )
        return Outcome.Success(run)
    }

    private fun executed(run: JudgingRun, arguments: JudgeArguments): Int {
        val judging: JudgeGatedDrafts = judgingTo(arguments.recordTo)
        val record: JudgingRecord = when (val executed: Outcome<JudgingRecord> = judging.execute(run, ::printPlan)) {
            is Outcome.Failure -> return failed(executed.failure)
            is Outcome.Success -> executed.value
        }
        val written: Outcome<Unit> = keptFile.write(arguments.keptTo, record.kept)
        if (written is Outcome.Failure) return failed(written.failure)
        output.println("kept ${record.kept.size} of ${record.entries.size} drafts to ${arguments.keptTo}")
        return ended(record.end)
    }

    private fun printPlan(header: JudgeHeader) {
        header.skipped.forEach { before: JudgedBefore ->
            output.println(
                "skipped ${before.frame.wordId} '${before.frame.frame}': judged before " +
                    "with ${header.prompt.value} on ${header.judge.value}: ${before.answer}",
            )
        }
        planTextOf(header.judge, header.judgeMost, header.judgeCap).forEach(output::println)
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
        errors.println("refusing the judge: $reason")
        return EXIT_USAGE
    }

    private fun failed(failure: RunFailure): Int {
        errors.println("the judge failed: $failure")
        return EXIT_NOT_COMPLETE
    }
}
