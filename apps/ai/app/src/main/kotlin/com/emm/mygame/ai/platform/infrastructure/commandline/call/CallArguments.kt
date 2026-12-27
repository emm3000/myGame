package com.emm.mygame.ai.platform.infrastructure.commandline.call

import com.emm.mygame.ai.platform.infrastructure.commandline.CapFlags
import com.emm.mygame.ai.platform.infrastructure.commandline.Flag
import com.emm.mygame.ai.platform.infrastructure.commandline.FlagValues
import com.emm.mygame.ai.platform.infrastructure.commandline.Read
import com.emm.mygame.ai.platform.infrastructure.commandline.map
import com.emm.mygame.ai.platform.infrastructure.commandline.datasetFlag
import com.emm.mygame.ai.platform.infrastructure.commandline.modelFlag
import com.emm.mygame.ai.platform.infrastructure.commandline.modelOf
import com.emm.mygame.ai.platform.infrastructure.commandline.modelParameterFlags
import com.emm.mygame.ai.platform.infrastructure.commandline.modelParametersOf
import com.emm.mygame.ai.platform.infrastructure.commandline.promptFlag
import com.emm.mygame.ai.platform.infrastructure.commandline.promptOf
import com.emm.mygame.ai.platform.infrastructure.commandline.retriesFlag
import com.emm.mygame.ai.platform.infrastructure.commandline.retryCountOf
import com.emm.mygame.ai.platform.infrastructure.commandline.usageOf
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelParameters
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import java.nio.file.Path

private val capFlags: CapFlags = CapFlags(mostRequests = 100, mostTokens = 100_000)

private val flags: List<Flag> =
    listOf(datasetFlag, promptFlag, modelFlag, capFlags.requests, capFlags.tokens, retriesFlag) + modelParameterFlags

data class CallArguments(
    val dataset: Path,
    val prompt: PromptId,
    val model: ModelId,
    val cap: RequestsAndTokens,
    val retryCount: Int,
    val parameters: ModelParameters,
) {
    companion object {
        val usage: String = usageOf(flags)

        fun read(arguments: List<String>): Read<CallArguments> =
            FlagValues.read(arguments, flags).map(::argumentsOf)
    }
}

private fun argumentsOf(values: FlagValues): CallArguments = CallArguments(
    dataset = Path.of(values.of(datasetFlag)),
    prompt = promptOf(values),
    model = modelOf(values),
    cap = capFlags.capOf(values),
    retryCount = retryCountOf(values),
    parameters = modelParametersOf(values),
)
