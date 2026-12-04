package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.contentreview.domain.ModelParameters
import com.emm.mygame.ai.contentreview.domain.PromptId
import com.emm.mygame.ai.drafting.domain.DraftingFailure
import com.emm.mygame.ai.drafting.domain.FrameKey
import com.emm.mygame.ai.drafting.domain.JudgedBefore
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.Outcome
import tools.jackson.core.JacksonException
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.listDirectoryEntries

data class JudgeIdentity(val prompt: PromptId, val judge: ModelId, val parameters: ModelParameters)

class JudgedRowsReader(private val json: JsonMapper) {
    fun read(directory: Path, identity: JudgeIdentity): Outcome<List<JudgedBefore>> {
        if (Files.notExists(directory)) return Outcome.Success(emptyList())
        val files: List<Path> = try {
            directory.listDirectoryEntries("*.jsonl").sorted()
        } catch (exception: IOException) {
            return unreadable(directory, "cannot list: ${exception.javaClass.simpleName}")
        }
        val judged: MutableMap<FrameKey, JudgedBefore> = linkedMapOf()
        for (file: Path in files) {
            when (val read: Outcome<List<JudgedBefore>> = judgedIn(file, identity)) {
                is Outcome.Failure -> return read
                is Outcome.Success ->
                    read.value.forEach { before: JudgedBefore -> judged.putIfAbsent(before.frame, before) }
            }
        }
        return Outcome.Success(judged.values.toList())
    }

    private fun judgedIn(file: Path, identity: JudgeIdentity): Outcome<List<JudgedBefore>> {
        val lines: List<String> = linesOf(file) ?: return unreadable(file, "cannot read the file")
        val nodes: List<JsonNode?> = lines.map(::treeOrNull)
        val unparsable: Int = nodes.indexOf(null)
        if (unparsable >= 0) return unreadable(file, "line ${unparsable + 1} is not JSON")
        val header: JsonNode? = nodes.firstOrNull()
        if (header == null || !isJudgeHeaderOf(header, identity)) return Outcome.Success(emptyList())
        return Outcome.Success(nodes.drop(1).filterNotNull().mapNotNull(::judgedBeforeOf))
    }

    private fun isJudgeHeaderOf(header: JsonNode, identity: JudgeIdentity): Boolean =
        header.path("line").asString("") == "header" &&
            header.path("step").asString("") == JUDGE_STEP &&
            header.path("prompt").asString("") == identity.prompt.value &&
            header.path("judge").asString("") == identity.judge.value &&
            header.path("parameters") == recordedParametersOf(identity)

    private fun recordedParametersOf(identity: JudgeIdentity): JsonNode =
        json.readTree(json.writeValueAsString(judgeParametersNodeOf(json, identity.parameters)))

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

private fun judgedBeforeOf(entry: JsonNode): JudgedBefore? {
    if (entry.path("line").asString("") != "entry") return null
    val answer: String = textOrNull(entry.path("verdict")) ?: textOrNull(entry.path("failure")) ?: return null
    val frame = FrameKey(wordId = entry.path("wordId").asString(""), frame = entry.path("frame").asString(""))
    return JudgedBefore(frame = frame, answer = answer)
}

private fun unreadable(path: Path, reason: String): Outcome<List<JudgedBefore>> =
    Outcome.Failure(DraftingFailure.RecordUnreadable(path.toString(), reason))

private fun textOrNull(node: JsonNode): String? = node.takeIf(JsonNode::isString)?.stringValue()
