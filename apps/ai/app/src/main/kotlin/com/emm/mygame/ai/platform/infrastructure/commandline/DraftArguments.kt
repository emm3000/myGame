package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.contentreview.domain.PromptId
import com.emm.mygame.ai.drafting.domain.DraftParameters
import com.emm.mygame.ai.drafting.infrastructure.thinkingLevelsByName
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import java.nio.file.Path

data class DraftArguments(
    val briefs: Path,
    val prompt: PromptId,
    val model: ModelId,
    val cap: RequestsAndTokens,
    val retryCount: Int,
    val parameters: DraftParameters,
    val recordTo: Path,
    val draftsTo: Path,
) {
    sealed interface Read {
        data class Accepted(val arguments: DraftArguments) : Read

        data class Refused(val reason: String) : Read
    }

    companion object {
        fun read(arguments: List<String>): Read =
            when (val read: FlagsRead<DraftFlag> = flagsRead(arguments, DraftFlag.entries)) {
                is FlagsRead.Refused -> Read.Refused(read.reason)
                is FlagsRead.Accepted -> Read.Accepted(argumentsOf(read.values))
            }
    }
}

private fun argumentsOf(values: Map<DraftFlag, String>): DraftArguments {
    val valueOf: (DraftFlag) -> String = values::getValue
    return DraftArguments(
        briefs = Path.of(valueOf(DraftFlag.Briefs)),
        prompt = PromptId(valueOf(DraftFlag.Prompt)),
        model = ModelId(valueOf(DraftFlag.Model)),
        cap = RequestsAndTokens(
            requests = valueOf(DraftFlag.CapRequests).toLong(),
            tokens = valueOf(DraftFlag.CapTokens).toLong(),
        ),
        retryCount = valueOf(DraftFlag.Retries).toInt(),
        parameters = DraftParameters(
            maxOutputTokens = valueOf(DraftFlag.MaxOutputTokens).toInt(),
            thinkingLevel = thinkingLevelsByName.getValue(valueOf(DraftFlag.ThinkingLevel)),
            seed = valueOf(DraftFlag.Seed).toLong(),
            temperature = valueOf(DraftFlag.Temperature).toDouble(),
            topP = valueOf(DraftFlag.TopP).toDouble(),
        ),
        recordTo = Path.of(valueOf(DraftFlag.RecordTo)).toAbsolutePath().normalize(),
        draftsTo = Path.of(valueOf(DraftFlag.DraftsTo)).toAbsolutePath().normalize(),
    )
}
