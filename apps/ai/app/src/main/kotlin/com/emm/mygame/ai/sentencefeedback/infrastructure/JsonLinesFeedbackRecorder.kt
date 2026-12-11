package com.emm.mygame.ai.sentencefeedback.infrastructure

import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.RunFailure.AnswerOffSchema.RefusedGeneration
import com.emm.mygame.ai.run.domain.RunHeader
import com.emm.mygame.ai.run.infrastructure.JsonLinesRecord
import com.emm.mygame.ai.run.infrastructure.nameOf
import com.emm.mygame.ai.run.infrastructure.tokensOf
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackEntry
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackRecorder
import com.emm.mygame.ai.sentencefeedback.domain.ModelFeedback
import com.emm.mygame.ai.sentencefeedback.domain.SentenceFeedback
import tools.jackson.databind.node.ObjectNode

class JsonLinesFeedbackRecorder(private val record: JsonLinesRecord) : FeedbackRecorder {
    override fun recordHeader(header: RunHeader): Outcome<Unit> = record.header(header)

    override fun recordEntry(entry: FeedbackEntry): Outcome<Unit> =
        record.entry { node: ObjectNode -> filled(node, entry) }

    override fun recordEnd(end: RunEnd): Outcome<Unit> = record.end(end)
}

private fun filled(node: ObjectNode, entry: FeedbackEntry): ObjectNode {
    node.put("example", entry.example.value)
    when (val answer: Outcome<ModelFeedback> = entry.answer) {
        is Outcome.Success -> answered(node, answer.value)
        is Outcome.Failure -> failed(node, answer.failure)
    }
    return node.put("latencyMs", entry.latency.toMillis())
}

private fun failed(node: ObjectNode, failure: RunFailure) {
    val refused: RefusedGeneration? = (failure as? RunFailure.AnswerOffSchema)?.refused
    node
        .putNull("kind")
        .putNull("correction")
        .put("failure", nameOf(failure))
        .put("servedModel", (failure as? RunFailure.ServedOtherModel)?.served?.value)
        .put("usageTokens", (failure as? RunFailure.AnswerOffSchema)?.usage?.let(::tokensOf))
        .putNull("cachedTokens")
        .putNull("promptTokens")
        .putNull("completionTokens")
        .put("errorCode", refused?.errorCode)
        .put("errorMessage", refused?.errorMessage)
        .put("failedGeneration", refused?.failedGeneration)
}

private fun answered(node: ObjectNode, answer: ModelFeedback) {
    val feedback: SentenceFeedback = answer.feedback
    node
        .put("kind", kindNameOf(feedback))
        .put("correction", (feedback as? SentenceFeedback.Corrected)?.correction)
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
