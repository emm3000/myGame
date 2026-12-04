package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.contentreview.domain.ModelParameters
import com.emm.mygame.ai.contentreview.domain.PromptId
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import java.nio.file.Path

data class RunArguments(
    val dataset: Path,
    val prompt: PromptId,
    val model: ModelId,
    val cap: RequestsAndTokens,
    val retryCount: Int,
    val parameters: ModelParameters,
    val recordTo: Path,
) {
    sealed interface Read {
        data class Accepted(val arguments: RunArguments) : Read

        data class Refused(val reason: String) : Read
    }

    companion object {
        fun read(arguments: List<String>): Read =
            when (val read: FlagsRead<RunFlag> = flagsRead(arguments, RunFlag.entries)) {
                is FlagsRead.Refused -> Read.Refused(read.reason)
                is FlagsRead.Accepted -> Read.Accepted(argumentsOf(read.values))
            }
    }
}

private fun argumentsOf(values: Map<RunFlag, String>): RunArguments {
    val valueOf: (RunFlag) -> String = values::getValue
    return RunArguments(
        dataset = Path.of(valueOf(RunFlag.Dataset)),
        prompt = PromptId(valueOf(RunFlag.Prompt)),
        model = ModelId(valueOf(RunFlag.Model)),
        cap = RequestsAndTokens(
            requests = valueOf(RunFlag.CapRequests).toLong(),
            tokens = valueOf(RunFlag.CapTokens).toLong(),
        ),
        retryCount = valueOf(RunFlag.Retries).toInt(),
        parameters = ModelParameters(
            maxCompletionTokens = valueOf(RunFlag.MaxCompletionTokens).toInt(),
            reasoningEffort = reasoningEffortsByName.getValue(valueOf(RunFlag.ReasoningEffort)),
            seed = valueOf(RunFlag.Seed).toLong(),
            temperature = valueOf(RunFlag.Temperature).toDouble(),
            topP = valueOf(RunFlag.TopP).toDouble(),
        ),
        recordTo = Path.of(valueOf(RunFlag.RecordTo)).toAbsolutePath().normalize(),
    )
}
