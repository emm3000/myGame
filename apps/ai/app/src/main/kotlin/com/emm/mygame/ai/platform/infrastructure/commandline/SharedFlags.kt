package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelParameters
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.domain.ReasoningEffort
import com.emm.mygame.ai.run.infrastructure.isFileInCheckoutRecordRoot
import com.emm.mygame.ai.run.infrastructure.recordRoot

private const val MOST_RETRIES: Long = 10

private val reasoningEffortsByName: Map<String, ReasoningEffort> = mapOf(
    "low" to ReasoningEffort.Low,
    "medium" to ReasoningEffort.Medium,
    "high" to ReasoningEffort.High,
)

internal val datasetFlag: Flag = textFlag("--dataset", "<path>", "a path")
internal val promptFlag: Flag = textFlag("--prompt", "<id>", "a prompt id")
internal val modelFlag: Flag = textFlag("--model", "<id>", "a model id")
internal val retriesFlag: Flag = wholeNumberFlag("--retries", least = 0, most = MOST_RETRIES)
internal val seedFlag: Flag = Flag("--seed", "<n>", "a whole number") { value: String -> value.toLongOrNull() != null }
internal val temperatureFlag: Flag = finiteNumberFlag("--temperature")
internal val topPFlag: Flag = finiteNumberFlag("--top-p")

private val maxCompletionTokensFlag: Flag =
    Flag("--max-completion-tokens", "<n>", "a whole number of at least 1", ::isWholeNumberOfAtLeastOne)
private val reasoningEffortFlag: Flag = choiceFlag("--reasoning-effort", reasoningEffortsByName.keys)

internal val modelParameterFlags: List<Flag> =
    listOf(maxCompletionTokensFlag, reasoningEffortFlag, seedFlag, temperatureFlag, topPFlag)

internal fun recordFileFlag(name: String): Flag =
    Flag(name, "<file>", "a file in the $recordRoot directory of a git checkout", ::isFileInCheckoutRecordRoot)

internal fun promptOf(values: FlagValues): PromptId = PromptId(values.of(promptFlag))

internal fun modelOf(values: FlagValues): ModelId = ModelId(values.of(modelFlag))

internal fun retryCountOf(values: FlagValues): Int = values.of(retriesFlag).toInt()

internal fun modelParametersOf(values: FlagValues): ModelParameters = ModelParameters(
    maxCompletionTokens = values.of(maxCompletionTokensFlag).toInt(),
    reasoningEffort = reasoningEffortsByName.getValue(values.of(reasoningEffortFlag)),
    seed = values.of(seedFlag).toLong(),
    temperature = values.of(temperatureFlag).toDouble(),
    topP = values.of(topPFlag).toDouble(),
)

private fun isWholeNumberOfAtLeastOne(value: String): Boolean = (value.toIntOrNull() ?: 0) >= 1
