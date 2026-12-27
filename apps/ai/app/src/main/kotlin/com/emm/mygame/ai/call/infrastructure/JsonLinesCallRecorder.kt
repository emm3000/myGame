package com.emm.mygame.ai.call.infrastructure

import com.emm.mygame.ai.call.domain.CallEntry
import com.emm.mygame.ai.call.domain.CallRecorder
import com.emm.mygame.ai.call.domain.ModelLine
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.RunFailure.AnswerOffSchema.RefusedGeneration
import com.emm.mygame.ai.run.domain.RunHeader
import com.emm.mygame.ai.run.infrastructure.JsonLinesRecord
import com.emm.mygame.ai.run.infrastructure.nameOf
import com.emm.mygame.ai.run.infrastructure.tokensOf
import tools.jackson.databind.node.ObjectNode

class JsonLinesCallRecorder(private val record: JsonLinesRecord) : CallRecorder {
    override fun recordHeader(header: RunHeader): Outcome<Unit> = record.header(header)

    override fun recordEntry(entry: CallEntry): Outcome<Unit> = record.entry { node: ObjectNode -> filled(node, entry) }

    override fun recordEnd(end: RunEnd): Outcome<Unit> = record.end(end)
}

private fun filled(node: ObjectNode, entry: CallEntry): ObjectNode {
    node.put("example", entry.example.value).put("promptBytes", entry.prompt.count)
    when (val answer: Outcome<ModelLine> = entry.answer) {
        is Outcome.Success -> answered(node, answer.value)
        is Outcome.Failure -> failed(node, answer.failure)
    }
    return node.put("requestsLeft", entry.requestsLeft).put("latencyMs", entry.latency.toMillis())
}

private fun answered(node: ObjectNode, answer: ModelLine) {
    node
        .put("callerLine", answer.line)
        .putNull("failure")
        .put("servedModel", answer.servedModel.value)
        .put("usageTokens", tokensOf(answer.usage))
        .put("cachedTokens", answer.cachedTokens)
        .put("promptTokens", answer.promptTokens)
        .put("completionTokens", answer.completionTokens)
        .putNull("errorCode")
        .putNull("errorMessage")
        .putNull("failedGeneration")
}

private fun failed(node: ObjectNode, failure: RunFailure) {
    val offSchema: RunFailure.AnswerOffSchema? = failure as? RunFailure.AnswerOffSchema
    val refused: RefusedGeneration? = offSchema?.refused
    node
        .putNull("callerLine")
        .put("failure", nameOf(failure))
        .put("servedModel", (failure as? RunFailure.ServedOtherModel)?.served?.value)
        .put("usageTokens", offSchema?.usage?.let(::tokensOf))
        .putNull("cachedTokens")
        .putNull("promptTokens")
        .putNull("completionTokens")
        .put("errorCode", refused?.errorCode)
        .put("errorMessage", refused?.errorMessage)
        .put("failedGeneration", refused?.failedGeneration)
}
