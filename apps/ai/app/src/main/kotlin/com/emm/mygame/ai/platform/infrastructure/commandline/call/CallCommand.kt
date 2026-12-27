package com.emm.mygame.ai.platform.infrastructure.commandline.call

import com.emm.mygame.ai.call.application.RunScriptedCalls
import com.emm.mygame.ai.call.application.ScriptedCallsRun
import com.emm.mygame.ai.call.domain.CallCandidate
import com.emm.mygame.ai.call.domain.CallDataset
import com.emm.mygame.ai.call.domain.CallPrompt
import com.emm.mygame.ai.call.domain.CallRecord
import com.emm.mygame.ai.call.domain.CallReport
import com.emm.mygame.ai.call.infrastructure.CallDatasetReader
import com.emm.mygame.ai.call.infrastructure.CallPromptReader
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
import com.emm.mygame.ai.run.domain.orReturn
import java.io.PrintStream

class CallCommand(
    private val prompts: CallPromptReader,
    private val datasets: CallDatasetReader,
    private val calls: RunScriptedCalls,
    private val retryPolicyOf: (retryCount: Int) -> RetryPolicy,
    private val output: PrintStream,
    private val errors: PrintStream,
) : Command {
    override fun run(arguments: List<String>): Int =
        when (val read: Read<CallArguments> = CallArguments.read(arguments)) {
            is Read.Refused -> refuse(read.reason)
            is Read.Accepted -> runOn(read.value)
        }

    private fun runOn(arguments: CallArguments): Int {
        val prompt: CallPrompt = prompts.read(arguments.prompt).orReturn { return failed(it.failure) }
        val dataset: CallDataset = datasets.read(arguments.dataset).orReturn { return failed(it.failure) }
        val run = ScriptedCallsRun(
            candidate = CallCandidate(model = arguments.model, prompt = prompt, parameters = arguments.parameters),
            dataset = dataset,
            ledger = SpendLedger(arguments.cap),
            retries = retryPolicyOf(arguments.retryCount),
        )
        return when (val executed: Outcome<CallRecord> = calls.execute(run, ::printPlan)) {
            is Outcome.Failure -> failed(executed.failure)
            is Outcome.Success -> reported(dataset, executed.value)
        }
    }

    private fun printPlan(header: RunHeader) {
        planTextOf(header.candidate, header.candidateMost, header.candidateCap).forEach(output::println)
    }

    private fun reported(dataset: CallDataset, record: CallRecord): Int {
        val report: CallReport = CallReport.of(dataset, record)
        callReportTextOf(record, report).forEach(output::println)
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
