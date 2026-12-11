package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.drafting.domain.EarlierJudgeRecord
import com.emm.mygame.ai.drafting.domain.EarlierJudgeRecords
import com.emm.mygame.ai.drafting.domain.FrameKey
import com.emm.mygame.ai.drafting.domain.JudgeIdentity
import com.emm.mygame.ai.drafting.domain.JudgedBefore
import com.emm.mygame.ai.drafting.domain.WordId
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelParameters
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.domain.ReasoningEffort
import com.emm.mygame.ai.run.infrastructure.putParameters
import com.emm.mygame.ai.run.infrastructure.reasoningEffortsByName
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.nio.file.Path

class JudgedRowsReader(private val directory: Path, private val json: JsonMapper) : EarlierJudgeRecords {
    override fun read(): Outcome<List<EarlierJudgeRecord>> =
        when (val read: Outcome<List<List<JsonNode>>> = recordsUnder(directory, json)) {
            is Outcome.Failure -> read
            is Outcome.Success -> Outcome.Success(read.value.mapNotNull(::judgeRecordOf))
        }

    private fun judgeRecordOf(nodes: List<JsonNode>): EarlierJudgeRecord? {
        val header: JsonNode = nodes.firstOrNull() ?: return null
        if (header.path("line").asString("") != "header" || header.path("step").asString("") != JUDGE_STEP) return null
        val identity: JudgeIdentity = identityOf(header) ?: return null
        return EarlierJudgeRecord(identity, nodes.drop(1).mapNotNull(::judgedBeforeOf))
    }

    private fun identityOf(header: JsonNode): JudgeIdentity? {
        val prompt: String = header.path("prompt").asString("").takeIf(String::isNotBlank) ?: return null
        val judge: String = header.path("judge").asString("").takeIf(String::isNotBlank) ?: return null
        val parameters: ModelParameters = parametersOf(header.path("parameters")) ?: return null
        return JudgeIdentity(PromptId(prompt), ModelId(judge), parameters)
    }

    private fun parametersOf(recorded: JsonNode): ModelParameters? {
        val maxCompletionTokens: Int = recorded.path("maxCompletionTokens").asInt(0)
        val effortName: String = recorded.path("reasoningEffort").asString("")
        if (maxCompletionTokens <= 0) return null
        val effort: ReasoningEffort = reasoningEffortsByName[effortName] ?: return null
        val parameters = ModelParameters(
            maxCompletionTokens = maxCompletionTokens,
            reasoningEffort = effort,
            seed = recorded.path("seed").asLong(0),
            temperature = recorded.path("temperature").asDouble(0.0),
            topP = recorded.path("topP").asDouble(0.0),
        )
        return parameters.takeIf { read: ModelParameters -> isWrittenAs(read, recorded) }
    }

    private fun isWrittenAs(parameters: ModelParameters, recorded: JsonNode): Boolean =
        json.readTree(json.writeValueAsString(json.createObjectNode().putParameters(parameters))).path("parameters") ==
            recorded
}

private fun judgedBeforeOf(entry: JsonNode): JudgedBefore? {
    if (entry.path("line").asString("") != "entry") return null
    val answer: String = textOrNull(entry.path("verdict")) ?: textOrNull(entry.path("failure")) ?: return null
    val wordId: String = entry.path("wordId").asString("").takeIf(String::isNotBlank) ?: return null
    val frame = FrameKey(wordId = WordId(wordId), frame = entry.path("frame").asString(""))
    return JudgedBefore(frame = frame, answer = answer)
}

private fun textOrNull(node: JsonNode): String? = node.takeIf(JsonNode::isString)?.stringValue()
