package com.emm.mygame.ai.contentreview.infrastructure

import com.emm.mygame.ai.contentreview.domain.ModelVerdict
import com.emm.mygame.ai.contentreview.domain.ReviewEntry
import com.emm.mygame.ai.contentreview.domain.ReviewRecorder
import com.emm.mygame.ai.contentreview.domain.Verdict
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.RunHeader
import com.emm.mygame.ai.run.infrastructure.JsonLinesRecord
import com.emm.mygame.ai.run.infrastructure.nameOf
import com.emm.mygame.ai.run.infrastructure.tokensOf
import tools.jackson.databind.node.ObjectNode

class JsonLinesReviewRecorder(private val record: JsonLinesRecord) : ReviewRecorder {
    override fun recordHeader(header: RunHeader): Outcome<Unit> = record.header(header)

    override fun recordEntry(entry: ReviewEntry): Outcome<Unit> =
        record.entry { node: ObjectNode -> filled(node, entry) }

    override fun recordEnd(end: RunEnd): Outcome<Unit> = record.end(end)
}

private fun filled(node: ObjectNode, entry: ReviewEntry): ObjectNode {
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
