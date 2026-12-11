package com.emm.mygame.ai.platform.infrastructure.commandline.judge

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
import com.emm.mygame.ai.platform.infrastructure.commandline.recordFileFlag
import com.emm.mygame.ai.platform.infrastructure.commandline.retriesFlag
import com.emm.mygame.ai.platform.infrastructure.commandline.retryCountOf
import com.emm.mygame.ai.platform.infrastructure.commandline.textFlag
import com.emm.mygame.ai.platform.infrastructure.commandline.usageOf
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelParameters
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.infrastructure.isCheckoutRecordRoot
import com.emm.mygame.ai.run.infrastructure.recordRoot
import java.nio.file.Path

private val capFlags: CapFlags = CapFlags(mostRequests = 30, mostTokens = 100_000)
private val rowsFlag: Flag = textFlag("--rows", "<path>", "a path")
private val recordToFlag: Flag =
    Flag("--record-to", "<dir>", "the $recordRoot directory of a git checkout", ::isCheckoutRecordRoot)
private val keptToFlag: Flag = recordFileFlag("--kept-to")

private val flags: List<Flag> =
    listOf(rowsFlag, promptFlag, modelFlag, capFlags.requests, capFlags.tokens, retriesFlag) + modelParameterFlags +
        listOf(recordToFlag, keptToFlag)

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
    companion object {
        val usage: String = usageOf(flags)

        fun read(arguments: List<String>): Read<JudgeArguments> = FlagValues.read(arguments, flags).map(::argumentsOf)
    }
}

private fun argumentsOf(values: FlagValues): JudgeArguments = JudgeArguments(
    rows = Path.of(values.of(rowsFlag)),
    prompt = promptOf(values),
    model = modelOf(values),
    cap = capFlags.capOf(values),
    retryCount = retryCountOf(values),
    parameters = modelParametersOf(values),
    recordTo = Path.of(values.of(recordToFlag)).toAbsolutePath().normalize(),
    keptTo = Path.of(values.of(keptToFlag)).toAbsolutePath().normalize(),
)
