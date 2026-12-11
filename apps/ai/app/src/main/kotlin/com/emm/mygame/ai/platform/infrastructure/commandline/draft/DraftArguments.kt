package com.emm.mygame.ai.platform.infrastructure.commandline.draft

import com.emm.mygame.ai.drafting.domain.DraftParameters
import com.emm.mygame.ai.drafting.infrastructure.thinkingLevelsByName
import com.emm.mygame.ai.platform.infrastructure.commandline.CapFlags
import com.emm.mygame.ai.platform.infrastructure.commandline.Flag
import com.emm.mygame.ai.platform.infrastructure.commandline.FlagValues
import com.emm.mygame.ai.platform.infrastructure.commandline.Read
import com.emm.mygame.ai.platform.infrastructure.commandline.map
import com.emm.mygame.ai.platform.infrastructure.commandline.choiceFlag
import com.emm.mygame.ai.platform.infrastructure.commandline.modelFlag
import com.emm.mygame.ai.platform.infrastructure.commandline.modelOf
import com.emm.mygame.ai.platform.infrastructure.commandline.promptFlag
import com.emm.mygame.ai.platform.infrastructure.commandline.promptOf
import com.emm.mygame.ai.platform.infrastructure.commandline.recordFileFlag
import com.emm.mygame.ai.platform.infrastructure.commandline.retriesFlag
import com.emm.mygame.ai.platform.infrastructure.commandline.retryCountOf
import com.emm.mygame.ai.platform.infrastructure.commandline.seedFlag
import com.emm.mygame.ai.platform.infrastructure.commandline.temperatureFlag
import com.emm.mygame.ai.platform.infrastructure.commandline.textFlag
import com.emm.mygame.ai.platform.infrastructure.commandline.topPFlag
import com.emm.mygame.ai.platform.infrastructure.commandline.usageOf
import com.emm.mygame.ai.platform.infrastructure.commandline.wholeNumberFlag
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import java.nio.file.Path

private const val MOST_OUTPUT_TOKENS: Long = 10_000

private val capFlags: CapFlags = CapFlags(mostRequests = 10, mostTokens = 300_000)
private val briefsFlag: Flag = textFlag("--briefs", "<path>", "a path")
private val maxOutputTokensFlag: Flag = wholeNumberFlag("--max-output-tokens", least = 1, most = MOST_OUTPUT_TOKENS)
private val thinkingLevelFlag: Flag = choiceFlag("--thinking-level", thinkingLevelsByName.keys)
private val draftsToFlag: Flag = recordFileFlag("--drafts-to")

private val flags: List<Flag> = listOf(
    briefsFlag,
    promptFlag,
    modelFlag,
    capFlags.requests,
    capFlags.tokens,
    retriesFlag,
    maxOutputTokensFlag,
    thinkingLevelFlag,
    seedFlag,
    temperatureFlag,
    topPFlag,
    draftsToFlag,
)

data class DraftArguments(
    val briefs: Path,
    val prompt: PromptId,
    val model: ModelId,
    val cap: RequestsAndTokens,
    val retryCount: Int,
    val parameters: DraftParameters,
    val draftsTo: Path,
) {
    companion object {
        val usage: String = usageOf(flags)

        fun read(arguments: List<String>): Read<DraftArguments> = FlagValues.read(arguments, flags).map(::argumentsOf)
    }
}

private fun argumentsOf(values: FlagValues): DraftArguments = DraftArguments(
    briefs = Path.of(values.of(briefsFlag)),
    prompt = promptOf(values),
    model = modelOf(values),
    cap = capFlags.capOf(values),
    retryCount = retryCountOf(values),
    parameters = DraftParameters(
        maxOutputTokens = values.of(maxOutputTokensFlag).toInt(),
        thinkingLevel = thinkingLevelsByName.getValue(values.of(thinkingLevelFlag)),
        seed = values.of(seedFlag).toLong(),
        temperature = values.of(temperatureFlag).toDouble(),
        topP = values.of(topPFlag).toDouble(),
    ),
    draftsTo = Path.of(values.of(draftsToFlag)).toAbsolutePath().normalize(),
)
