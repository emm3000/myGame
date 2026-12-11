package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.contentreview.domain.ModelVerdict
import com.emm.mygame.ai.contentreview.infrastructure.namesByVerdict
import com.emm.mygame.ai.drafting.domain.JudgeEntry
import com.emm.mygame.ai.drafting.domain.JudgeHeader
import com.emm.mygame.ai.drafting.domain.JudgeRecorder
import com.emm.mygame.ai.drafting.domain.JudgedBefore
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.infrastructure.JsonLinesRecord
import com.emm.mygame.ai.run.infrastructure.nameOf
import com.emm.mygame.ai.run.infrastructure.putCount
import com.emm.mygame.ai.run.infrastructure.putParameters
import com.emm.mygame.ai.run.infrastructure.tokensOf
import tools.jackson.databind.node.ArrayNode
import tools.jackson.databind.node.ObjectNode

class JsonLinesJudgeRecorder(private val record: JsonLinesRecord) : JudgeRecorder {
    override fun recordHeader(header: JudgeHeader): Outcome<Unit> =
        record.header(header.start, header.judge, header.prompt) { node: ObjectNode -> headerFilled(node, header) }

    override fun recordEntry(entry: JudgeEntry): Outcome<Unit> =
        record.entry { node: ObjectNode -> entryFilled(node, entry) }

    override fun recordEnd(end: RunEnd): Outcome<Unit> = record.end(end)
}

private fun headerFilled(node: ObjectNode, header: JudgeHeader): ObjectNode {
    node.put("step", JUDGE_STEP)
        .put("judge", header.judge.value)
        .put("prompt", header.prompt.value)
        .put("start", header.start.toString())
        .putParameters(header.parameters)
        .putCount("judgeCap", header.judgeCap)
        .putCount("judgeMost", header.judgeMost)
    val skipped: ArrayNode = node.putArray("skipped")
    header.skipped.forEach { before: JudgedBefore ->
        skipped.addObject()
            .put("wordId", before.frame.wordId.value)
            .put("frame", before.frame.frame)
            .put("answer", before.answer)
    }
    return node
}

private fun entryFilled(node: ObjectNode, entry: JudgeEntry): ObjectNode {
    node.put("wordId", entry.draft.wordId.value)
        .put("fromLessonId", entry.draft.fromLessonId.value)
        .put("frame", entry.draft.frame)
        .put("kept", entry.isKept)
    return when (entry) {
        is JudgeEntry.GateFailed -> gateFailedFilled(node, entry)
        is JudgeEntry.Judged -> judgedFilled(node, entry)
    }
}

private fun gateFailedFilled(node: ObjectNode, entry: JudgeEntry.GateFailed): ObjectNode {
    val failures: ArrayNode = node.putArray("gateFailures")
    entry.failures.forEach(failures::add)
    return node.putNull("verdict").putNull("failure").putNull("servedModel").putNull("fingerprint")
        .putNull("usageTokens").putNull("latencyMs")
}

private fun judgedFilled(node: ObjectNode, entry: JudgeEntry.Judged): ObjectNode {
    node.putNull("gateFailures")
    when (val answer: Outcome<ModelVerdict> = entry.answer) {
        is Outcome.Success ->
            node.put("verdict", namesByVerdict.getValue(answer.value.verdict))
                .putNull("failure")
                .put("servedModel", answer.value.servedModel.value)
                .put("fingerprint", answer.value.fingerprint)
                .put("usageTokens", tokensOf(answer.value.usage))
        is Outcome.Failure ->
            node.putNull("verdict")
                .put("failure", nameOf(answer.failure))
                .put("servedModel", (answer.failure as? RunFailure.ServedOtherModel)?.served?.value)
                .putNull("fingerprint")
                .put("usageTokens", (answer.failure as? RunFailure.AnswerOffSchema)?.let { tokensOf(it.usage) })
    }
    return node.put("latencyMs", entry.latency.toMillis())
}
