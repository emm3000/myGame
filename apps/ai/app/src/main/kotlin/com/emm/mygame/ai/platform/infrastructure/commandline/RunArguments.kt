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
        fun read(arguments: List<String>): Read = when (val given: Given = valuesOf(arguments)) {
            is Given.Refused -> Read.Refused(given.reason)
            is Given.Values -> checked(given.values)
        }
    }
}

private sealed interface Given {
    data class Values(val values: Map<RunFlag, String>) : Given

    data class Refused(val reason: String) : Given
}

private sealed interface PairRead {
    data class Accepted(val flag: RunFlag, val value: String) : PairRead

    data class Refused(val reason: String) : PairRead
}

private fun valuesOf(arguments: List<String>): Given {
    val values: MutableMap<RunFlag, String> = mutableMapOf()
    for (pair: List<String> in arguments.chunked(2)) {
        when (val read: PairRead = pairRead(pair, values.keys)) {
            is PairRead.Refused -> return Given.Refused(read.reason)
            is PairRead.Accepted -> values[read.flag] = read.value
        }
    }
    return Given.Values(values)
}

private fun pairRead(pair: List<String>, given: Set<RunFlag>): PairRead {
    val name: String = pair.first()
    val flag: RunFlag? = RunFlag.entries.firstOrNull { flag: RunFlag -> flag.flag == name }
    return when {
        flag == null -> PairRead.Refused("unknown flag $name")
        pair.size < 2 -> PairRead.Refused("$name needs a value")
        flag in given -> PairRead.Refused("$name given twice")
        else -> PairRead.Accepted(flag, pair[1])
    }
}

private fun checked(values: Map<RunFlag, String>): RunArguments.Read {
    val missing: RunFlag? = RunFlag.entries.firstOrNull { flag: RunFlag -> flag !in values }
    if (missing != null) return RunArguments.Read.Refused("missing ${missing.flag}")
    val malformed: RunFlag? = RunFlag.entries.firstOrNull { flag: RunFlag -> !flag.isWellFormed(values.getValue(flag)) }
    if (malformed != null) return RunArguments.Read.Refused(malformedReason(malformed, values.getValue(malformed)))
    return RunArguments.Read.Accepted(argumentsOf(values))
}

private fun malformedReason(flag: RunFlag, value: String): String =
    "malformed ${flag.flag}: '$value', expected ${flag.expected}"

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
