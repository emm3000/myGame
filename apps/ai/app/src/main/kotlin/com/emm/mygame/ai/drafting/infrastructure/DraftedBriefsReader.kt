package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.contentreview.domain.PromptId
import com.emm.mygame.ai.drafting.domain.BriefKey
import com.emm.mygame.ai.drafting.domain.DraftingFailure
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.Outcome
import tools.jackson.core.JacksonException
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.listDirectoryEntries

class DraftedBriefsReader(private val json: JsonMapper) {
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
        val lines: List<String> = linesOf(file) ?: return unreadable(file, "cannot read the file")
        val nodes: List<JsonNode?> = lines.map(::treeOrNull)
        val unparsable: Int = nodes.indexOf(null)
        if (unparsable >= 0) return unreadable(file, "line ${unparsable + 1} is not JSON")
        val header: JsonNode? = nodes.firstOrNull()
        if (header == null || !isDraftHeaderOf(header, prompt, model)) return Outcome.Success(emptySet())
        return Outcome.Success(briefsDraftedIn(nodes.drop(1).filterNotNull()))
    }

    private fun treeOrNull(line: String): JsonNode? = try {
        json.readTree(line)
    } catch (ignored: JacksonException) {
        null
    }
}

private fun linesOf(file: Path): List<String>? = try {
    Files.readAllLines(file)
} catch (ignored: IOException) {
    null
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
