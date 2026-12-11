package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.drafting.domain.BriefKey
import com.emm.mygame.ai.drafting.domain.EarlierDraftRecord
import com.emm.mygame.ai.drafting.domain.EarlierDraftRecords
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptId
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.nio.file.Path

class DraftedBriefsReader(private val directory: Path, json: JsonMapper) : EarlierDraftRecords {
    private val recordLines = RecordLines(json)

    override fun read(): Outcome<List<EarlierDraftRecord>> =
        when (val read: Outcome<List<List<JsonNode>>> = recordLines.readUnder(directory)) {
            is Outcome.Failure -> read
            is Outcome.Success -> Outcome.Success(read.value.mapNotNull(::draftRecordOf))
        }
}

private fun draftRecordOf(nodes: List<JsonNode>): EarlierDraftRecord? {
    val header: JsonNode = nodes.firstOrNull() ?: return null
    if (header.path("line").asString("") != "header" || header.path("step").asString("") != DRAFT_STEP) return null
    val prompt: String = header.path("prompt").asString("").takeIf(String::isNotBlank) ?: return null
    val candidate: String = header.path("candidate").asString("").takeIf(String::isNotBlank) ?: return null
    return EarlierDraftRecord(PromptId(prompt), ModelId(candidate), briefsDraftedIn(nodes.drop(1)))
}

private fun briefsDraftedIn(entries: List<JsonNode>): Set<BriefKey> = entries
    .filter { node: JsonNode -> node.path("line").asString("") == "entry" && holdsDrafts(node) }
    .map { node: JsonNode -> BriefKey(node.path("wordId").asString(""), node.path("fromLessonId").asString("")) }
    .toSet()

private fun holdsDrafts(entry: JsonNode): Boolean = entry.path("drafts").isArray && !entry.path("drafts").isEmpty
