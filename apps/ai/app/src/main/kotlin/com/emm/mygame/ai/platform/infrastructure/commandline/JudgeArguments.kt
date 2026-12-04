package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.contentreview.domain.ModelParameters
import com.emm.mygame.ai.contentreview.domain.PromptId
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import java.nio.file.Path

data class JudgeArguments(
    val rows: Path,
    val prompt: PromptId,
    val model: ModelId,
    val cap: RequestsAndTokens,
    val retryCount: Int,
    val parameters: ModelParameters,
    val recordTo: Path,
    val keptTo: Path,
) {
    sealed interface Read {
        data class Accepted(val arguments: JudgeArguments) : Read

        data class Refused(val reason: String) : Read
    }

    companion object {
        fun read(arguments: List<String>): Read =
            when (val read: FlagsRead<JudgeFlag> = flagsRead(arguments, JudgeFlag.entries)) {
                is FlagsRead.Refused -> Read.Refused(read.reason)
                is FlagsRead.Accepted -> Read.Accepted(argumentsOf(read.values))
            }
    }
}

private fun argumentsOf(values: Map<JudgeFlag, String>): JudgeArguments {
    val valueOf: (JudgeFlag) -> String = values::getValue
    return JudgeArguments(
        rows = Path.of(valueOf(JudgeFlag.Rows)),
        prompt = PromptId(valueOf(JudgeFlag.Prompt)),
        model = ModelId(valueOf(JudgeFlag.Model)),
        cap = RequestsAndTokens(
            requests = valueOf(JudgeFlag.CapRequests).toLong(),
            tokens = valueOf(JudgeFlag.CapTokens).toLong(),
        ),
        retryCount = valueOf(JudgeFlag.Retries).toInt(),
        parameters = ModelParameters(
            maxCompletionTokens = valueOf(JudgeFlag.MaxCompletionTokens).toInt(),
            reasoningEffort = reasoningEffortsByName.getValue(valueOf(JudgeFlag.ReasoningEffort)),
            seed = valueOf(JudgeFlag.Seed).toLong(),
            temperature = valueOf(JudgeFlag.Temperature).toDouble(),
            topP = valueOf(JudgeFlag.TopP).toDouble(),
        ),
        recordTo = Path.of(valueOf(JudgeFlag.RecordTo)).toAbsolutePath().normalize(),
        keptTo = Path.of(valueOf(JudgeFlag.KeptTo)).toAbsolutePath().normalize(),
    )
}
