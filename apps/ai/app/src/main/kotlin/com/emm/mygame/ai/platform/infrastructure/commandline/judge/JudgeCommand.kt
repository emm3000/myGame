package com.emm.mygame.ai.platform.infrastructure.commandline.judge

import com.emm.mygame.ai.contentreview.domain.ReviewPrompt
import com.emm.mygame.ai.drafting.application.JudgeGatedDrafts
import com.emm.mygame.ai.drafting.application.JudgingRun
import com.emm.mygame.ai.drafting.domain.GatedDraft
import com.emm.mygame.ai.drafting.domain.JudgeHeader
import com.emm.mygame.ai.drafting.domain.JudgeRecorder
import com.emm.mygame.ai.drafting.domain.JudgingRecord
import com.emm.mygame.ai.drafting.infrastructure.JudgeRecording
import com.emm.mygame.ai.platform.infrastructure.commandline.Command
import com.emm.mygame.ai.platform.infrastructure.commandline.EXIT_NOT_COMPLETE
import com.emm.mygame.ai.platform.infrastructure.commandline.EXIT_USAGE
import com.emm.mygame.ai.platform.infrastructure.commandline.Read
import com.emm.mygame.ai.platform.infrastructure.commandline.endTextOf
import com.emm.mygame.ai.platform.infrastructure.commandline.exitStatusOf
import com.emm.mygame.ai.platform.infrastructure.commandline.planTextOf
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RetryPolicy
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.SpendLedger
import java.io.PrintStream
import java.nio.file.Path

class JudgeCommand(
    private val sources: JudgeSources,
    private val judgingWith: (recordTo: Path, recorder: JudgeRecorder) -> JudgeGatedDrafts,
    private val recording: JudgeRecording,
    private val retryPolicyOf: (retryCount: Int) -> RetryPolicy,
    private val output: PrintStream,
    private val errors: PrintStream,
) : Command {
    override fun run(arguments: List<String>): Int =
        when (val read: Read<JudgeArguments> = JudgeArguments.read(arguments)) {
            is Read.Refused -> refuse(read.reason)
            is Read.Accepted -> judgeOn(read.value)
        }

    private fun judgeOn(arguments: JudgeArguments): Int {
        val recorder: JudgeRecorder =
            when (val opened: Outcome<JudgeRecorder> = recording.to(arguments.recordTo, arguments.keptTo)) {
                is Outcome.Failure -> return failed(opened.failure)
                is Outcome.Success -> opened.value
            }
        val prompt: ReviewPrompt = when (val read: Outcome<ReviewPrompt> = sources.prompts.read(arguments.prompt)) {
            is Outcome.Failure -> return failed(read.failure)
            is Outcome.Success -> read.value
        }
        return when (val read: Outcome<JudgingRun> = judgingRunOf(arguments, prompt)) {
            is Outcome.Failure -> failed(read.failure)
            is Outcome.Success -> executed(read.value, judgingWith(arguments.recordTo, recorder), arguments.keptTo)
        }
    }

    private fun judgingRunOf(arguments: JudgeArguments, prompt: ReviewPrompt): Outcome<JudgingRun> {
        val gated: List<GatedDraft> = when (val read = sources.gatedDrafts.read(arguments.rows)) {
            is Outcome.Failure -> return read
            is Outcome.Success -> read.value
        }
        val run = JudgingRun(
            judge = arguments.model,
            prompt = prompt,
            gatedDrafts = gated,
            parameters = arguments.parameters,
            ledger = SpendLedger(arguments.cap),
            retries = retryPolicyOf(arguments.retryCount),
        )
        return Outcome.Success(run)
    }

    private fun executed(run: JudgingRun, judging: JudgeGatedDrafts, keptTo: Path): Int {
        val record: JudgingRecord = when (val executed: Outcome<JudgingRecord> = judging.execute(run, ::printPlan)) {
            is Outcome.Failure -> return failed(executed.failure)
            is Outcome.Success -> executed.value
        }
        output.println("kept ${record.kept.size} of ${record.entries.size} drafts to $keptTo")
        output.println(endTextOf(record.end))
        return exitStatusOf(record.end)
    }

    private fun printPlan(header: JudgeHeader) {
        header.skipped.forEach { before ->
            output.println(
                "skipped ${before.frame.wordId} '${before.frame.frame}': judged before " +
                    "with ${header.prompt.value} on ${header.judge.value}: ${before.answer}",
            )
        }
        planTextOf(header.judge, header.judgeMost, header.judgeCap).forEach(output::println)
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
