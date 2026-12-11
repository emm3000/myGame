package com.emm.mygame.ai.platform.infrastructure.commandline.serve

import com.emm.mygame.ai.platform.infrastructure.commandline.CapFlags
import com.emm.mygame.ai.platform.infrastructure.commandline.Flag
import com.emm.mygame.ai.platform.infrastructure.commandline.FlagValues
import com.emm.mygame.ai.platform.infrastructure.commandline.Read
import com.emm.mygame.ai.platform.infrastructure.commandline.map
import com.emm.mygame.ai.platform.infrastructure.commandline.modelFlag
import com.emm.mygame.ai.platform.infrastructure.commandline.modelOf
import com.emm.mygame.ai.platform.infrastructure.commandline.modelParameterFlags
import com.emm.mygame.ai.platform.infrastructure.commandline.modelParametersOf
import com.emm.mygame.ai.platform.infrastructure.commandline.promptFlag
import com.emm.mygame.ai.platform.infrastructure.commandline.promptOf
import com.emm.mygame.ai.platform.infrastructure.commandline.usageOf
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelParameters
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.domain.RequestsAndTokens

private val capFlags: CapFlags = CapFlags(mostRequests = 1_000, mostTokens = 300_000)

private val flags: List<Flag> = listOf(promptFlag, modelFlag, capFlags.requests, capFlags.tokens) + modelParameterFlags

data class ServeArguments(
    val prompt: PromptId,
    val model: ModelId,
    val cap: RequestsAndTokens,
    val parameters: ModelParameters,
    val environment: ServeEnvironment,
) {
    companion object {
        val usage: String = "${usageOf(flags)}, with $PORT_VARIABLE and $TOKEN_VARIABLE set"

        fun read(arguments: List<String>, environment: (String) -> String?): Read<ServeArguments> {
            val values: FlagValues = when (val read: Read<FlagValues> = FlagValues.read(arguments, flags)) {
                is Read.Refused -> return read
                is Read.Accepted -> read.value
            }
            return ServeEnvironment.read(environment).map { served: ServeEnvironment -> argumentsOf(values, served) }
        }
    }
}

private fun argumentsOf(values: FlagValues, environment: ServeEnvironment): ServeArguments = ServeArguments(
    prompt = promptOf(values),
    model = modelOf(values),
    cap = capFlags.capOf(values),
    parameters = modelParametersOf(values),
    environment = environment,
)
