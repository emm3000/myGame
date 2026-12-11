package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.drafting.domain.BriefKey
import com.emm.mygame.ai.drafting.domain.Draft
import com.emm.mygame.ai.drafting.domain.DraftEntry
import com.emm.mygame.ai.drafting.domain.DraftHeader
import com.emm.mygame.ai.drafting.domain.DraftRecorder
import com.emm.mygame.ai.drafting.domain.ModelDrafts
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.infrastructure.JsonLinesRecord
import com.emm.mygame.ai.run.infrastructure.nameOf
import com.emm.mygame.ai.run.infrastructure.putCount
import com.emm.mygame.ai.run.infrastructure.tokensOf
import tools.jackson.databind.node.ArrayNode
import tools.jackson.databind.node.ObjectNode

class JsonLinesDraftRecorder(private val record: JsonLinesRecord) : DraftRecorder {
    override fun recordHeader(header: DraftHeader): Outcome<Unit> =
        record.header(header.start, header.candidate, header.prompt) { node: ObjectNode -> headerFilled(node, header) }

    override fun recordEntry(entry: DraftEntry): Outcome<Unit> =
        record.line { node: ObjectNode -> entryFilled(node, entry) }

    override fun recordEnd(end: RunEnd): Outcome<Unit> = record.end(end)
}

private fun headerFilled(node: ObjectNode, header: DraftHeader): ObjectNode {
    node.put("step", DRAFT_STEP)
        .put("candidate", header.candidate.value)
        .put("prompt", header.prompt.value)
        .put("start", header.start.toString())
    node.putObject("parameters")
        .put("maxOutputTokens", header.parameters.maxOutputTokens)
        .put("thinkingLevel", namesByThinkingLevel.getValue(header.parameters.thinkingLevel))
        .put("seed", header.parameters.seed)
        .put("temperature", header.parameters.temperature)
        .put("topP", header.parameters.topP)
    node.putCount("candidateCap", header.candidateCap).putCount("candidateMost", header.candidateMost)
    val skipped: ArrayNode = node.putArray("skipped")
    header.skipped.forEach { key: BriefKey -> briefFilled(skipped.addObject(), key) }
    return node
}

private fun entryFilled(node: ObjectNode, entry: DraftEntry): ObjectNode {
    briefFilled(node, entry.brief).put("line", "entry")
    when (val answer: Outcome<ModelDrafts> = entry.answer) {
        is Outcome.Success -> {
            val drafts: ArrayNode = node.putArray("drafts")
            entry.drafts.forEach { draft: Draft -> drafts.add(draft.frame) }
            node.putNull("failure")
                .put("servedModel", answer.value.servedModel.value)
                .put("usageTokens", tokensOf(answer.value.usage))
        }
        is Outcome.Failure ->
            node.putNull("drafts")
                .put("failure", nameOf(answer.failure))
                .put("servedModel", (answer.failure as? RunFailure.ServedOtherModel)?.served?.value)
                .put("usageTokens", (answer.failure as? RunFailure.AnswerOffSchema)?.let { tokensOf(it.usage) })
    }
    return node.put("latencyMs", entry.latency.toMillis())
}

private fun briefFilled(node: ObjectNode, key: BriefKey): ObjectNode =
    node.put("wordId", key.wordId.value).put("fromLessonId", key.fromLessonId.value)
