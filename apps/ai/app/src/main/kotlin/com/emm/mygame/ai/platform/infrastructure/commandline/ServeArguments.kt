package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.contentreview.domain.ModelParameters
import com.emm.mygame.ai.contentreview.domain.PromptId
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.RequestsAndTokens

data class ServeArguments(
    val prompt: PromptId,
    val model: ModelId,
    val cap: RequestsAndTokens,
    val parameters: ModelParameters,
    val environment: ServeEnvironment,
) {
    sealed interface Read {
        data class Accepted(val arguments: ServeArguments) : Read

        data class Refused(val reason: String) : Read
    }

    companion object {
        fun read(arguments: List<String>, environment: (String) -> String?): Read {
            val values: Map<ServeFlag, String> = when (val read = flagsRead(arguments, ServeFlag.entries)) {
                is FlagsRead.Refused -> return Read.Refused(read.reason)
                is FlagsRead.Accepted -> read.values
            }
            return when (val served: ServeEnvironment.Read = ServeEnvironment.read(environment)) {
                is ServeEnvironment.Read.Refused -> Read.Refused(served.reason)
                is ServeEnvironment.Read.Accepted -> Read.Accepted(argumentsOf(values, served.environment))
            }
        }
    }
}

private fun argumentsOf(values: Map<ServeFlag, String>, environment: ServeEnvironment): ServeArguments {
    val valueOf: (ServeFlag) -> String = values::getValue
    return ServeArguments(
        prompt = PromptId(valueOf(ServeFlag.Prompt)),
        model = ModelId(valueOf(ServeFlag.Model)),
        cap = RequestsAndTokens(
            requests = valueOf(ServeFlag.CapRequests).toLong(),
            tokens = valueOf(ServeFlag.CapTokens).toLong(),
        ),
        parameters = ModelParameters(
            maxCompletionTokens = valueOf(ServeFlag.MaxCompletionTokens).toInt(),
            reasoningEffort = reasoningEffortsByName.getValue(valueOf(ServeFlag.ReasoningEffort)),
            seed = valueOf(ServeFlag.Seed).toLong(),
            temperature = valueOf(ServeFlag.Temperature).toDouble(),
            topP = valueOf(ServeFlag.TopP).toDouble(),
        ),
        environment = environment,
    )
}
