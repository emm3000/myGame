package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.contentreview.domain.PromptId
import com.emm.mygame.ai.drafting.domain.BriefKey
import com.emm.mygame.ai.drafting.domain.DraftingFailure
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.Outcome
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.listDirectoryEntries

class DraftedBriefsReader(json: JsonMapper) {
    private val recordLines = RecordLines(json)

    fun read(directory: Path, prompt: PromptId, model: ModelId): Outcome<Set<BriefKey>> {
        if (Files.notExists(directory)) return Outcome.Success(emptySet())
        val files: List<Path> = try {
            directory.listDirectoryEntries("*.jsonl").sorted()
        } catch (exception: IOException) {
            return unreadable(directory, "cannot list: ${exception.javaClass.simpleName}")
        }
        val drafted: MutableSet<BriefKey> = mutableSetOf()
        for (file: Path in files) {
            when (val read: Outcome<Set<BriefKey>> = draftedIn(file, prompt, model)) {
                is Outcome.Failure -> return read
                is Outcome.Success -> drafted += read.value
            }
        }
        return Outcome.Success(drafted)
    }

    private fun draftedIn(file: Path, prompt: PromptId, model: ModelId): Outcome<Set<BriefKey>> {
        val nodes: List<JsonNode> = when (val read: Outcome<List<JsonNode>> = recordLines.read(file)) {
            is Outcome.Failure -> return read
            is Outcome.Success -> read.value
        }
        val header: JsonNode? = nodes.firstOrNull()
        if (header == null || !isDraftHeaderOf(header, prompt, model)) return Outcome.Success(emptySet())
        return Outcome.Success(briefsDraftedIn(nodes.drop(1)))
    }
}

private fun briefsDraftedIn(entries: List<JsonNode>): Set<BriefKey> = entries
    .filter { node: JsonNode -> node.path("line").asString("") == "entry" && holdsDrafts(node) }
    .map { node: JsonNode -> BriefKey(node.path("wordId").asString(""), node.path("fromLessonId").asString("")) }
    .toSet()

private fun isDraftHeaderOf(header: JsonNode, prompt: PromptId, model: ModelId): Boolean =
    header.path("line").asString("") == "header" &&
        header.path("step").asString("") == DRAFT_STEP &&
        header.path("prompt").asString("") == prompt.value &&
        header.path("candidate").asString("") == model.value

private fun holdsDrafts(entry: JsonNode): Boolean = entry.path("drafts").isArray && !entry.path("drafts").isEmpty

private fun unreadable(path: Path, reason: String): Outcome<Set<BriefKey>> =
    Outcome.Failure(DraftingFailure.RecordUnreadable(path.toString(), reason))
