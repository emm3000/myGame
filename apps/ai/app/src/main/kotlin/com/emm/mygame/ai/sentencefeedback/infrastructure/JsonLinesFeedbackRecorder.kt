package com.emm.mygame.ai.sentencefeedback.infrastructure

import com.emm.mygame.ai.contentreview.domain.RunEnd
import com.emm.mygame.ai.contentreview.domain.RunHeader
import com.emm.mygame.ai.contentreview.infrastructure.JsonLinesRecord
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestEnd
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackEntry
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackRecorder
import com.emm.mygame.ai.sentencefeedback.domain.ModelFeedback
import com.emm.mygame.ai.sentencefeedback.domain.SentenceFeedback
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ObjectNode
import java.nio.file.Path

class JsonLinesFeedbackRecorder(directory: Path, json: JsonMapper) : FeedbackRecorder {
    private val record: JsonLinesRecord = JsonLinesRecord(directory, json)

    override fun recordHeader(header: RunHeader): Outcome<Unit> = record.header(header)

    override fun recordEntry(entry: FeedbackEntry): Outcome<Unit> =
        record.entry { node: ObjectNode -> filled(node, entry) }

    override fun recordEnd(end: RunEnd): Outcome<Unit> = record.end(end)
}

private fun filled(node: ObjectNode, entry: FeedbackEntry): ObjectNode {
    node.put("example", entry.example.value)
    when (val answer: Outcome<ModelFeedback> = entry.answer) {
        is Outcome.Success -> answered(node, answer.value)
        is Outcome.Failure ->
            node
                .putNull("kind")
                .putNull("correction")
                .put("failure", answer.failure.javaClass.simpleName)
                .put("servedModel", (answer.failure as? RunFailure.ServedOtherModel)?.served?.value)
                .put("usageTokens", (answer.failure as? RunFailure.AnswerOffSchema)?.usage?.let(::tokensOf))
                .putNull("cachedTokens")
    }
    return node.put("latencyMs", entry.latency.toMillis())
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
}

private fun kindNameOf(feedback: SentenceFeedback): String = when (feedback) {
    SentenceFeedback.Natural -> "natural"
    is SentenceFeedback.Corrected -> "corrected"
    SentenceFeedback.Unclear -> "unclear"
}

private fun tokensOf(usage: RequestEnd): Long? = (usage as? RequestEnd.WithUsage)?.tokens
