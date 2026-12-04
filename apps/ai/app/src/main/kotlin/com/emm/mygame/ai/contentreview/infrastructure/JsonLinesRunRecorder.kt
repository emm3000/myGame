package com.emm.mygame.ai.contentreview.infrastructure

import com.emm.mygame.ai.contentreview.domain.ModelVerdict
import com.emm.mygame.ai.contentreview.domain.RunEnd
import com.emm.mygame.ai.contentreview.domain.RunEntry
import com.emm.mygame.ai.contentreview.domain.RunHeader
import com.emm.mygame.ai.contentreview.domain.RunRecorder
import com.emm.mygame.ai.contentreview.domain.Verdict
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunFailure
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ObjectNode
import java.nio.file.Path

class JsonLinesRunRecorder(directory: Path, json: JsonMapper) : RunRecorder {
    private val record: JsonLinesRecord = JsonLinesRecord(directory, json)

    override fun recordHeader(header: RunHeader): Outcome<Unit> = record.header(header)

    override fun recordEntry(entry: RunEntry): Outcome<Unit> = record.entry { node: ObjectNode -> filled(node, entry) }

    override fun recordEnd(end: RunEnd): Outcome<Unit> = record.end(end)
}

private fun filled(node: ObjectNode, entry: RunEntry): ObjectNode {
    node.put("example", entry.example.value)
    when (val answer: Outcome<ModelVerdict> = entry.answer) {
        is Outcome.Success ->
            node
                .put("verdict", nameOf(answer.value.verdict))
                .putNull("failure")
                .put("servedModel", answer.value.servedModel.value)
                .put("fingerprint", answer.value.fingerprint)
                .put("usageTokens", tokensOf(answer.value.usage))
        is Outcome.Failure ->
            node
                .putNull("verdict")
                .put("failure", nameOf(answer.failure))
                .put("servedModel", (answer.failure as? RunFailure.ServedOtherModel)?.served?.value)
                .putNull("fingerprint")
                .put("usageTokens", (answer.failure as? RunFailure.AnswerOffSchema)?.let { tokensOf(it.usage) })
    }
    return node.put("latencyMs", entry.latency.toMillis())
}

private fun nameOf(verdict: Verdict): String = namesByVerdict.getValue(verdict)
