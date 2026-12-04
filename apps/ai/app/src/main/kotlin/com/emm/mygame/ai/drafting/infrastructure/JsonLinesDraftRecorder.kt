package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.drafting.domain.BriefKey
import com.emm.mygame.ai.drafting.domain.Draft
import com.emm.mygame.ai.drafting.domain.DraftEntry
import com.emm.mygame.ai.drafting.domain.DraftHeader
import com.emm.mygame.ai.drafting.domain.DraftRecorder
import com.emm.mygame.ai.drafting.domain.DraftingFailure
import com.emm.mygame.ai.drafting.domain.DraftingRunEnd
import com.emm.mygame.ai.drafting.domain.ModelDrafts
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestEnd
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunFailure
import tools.jackson.databind.node.ArrayNode
import tools.jackson.databind.node.ObjectNode
import tools.jackson.databind.json.JsonMapper
import java.io.IOException
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption

class JsonLinesDraftRecorder(private val directory: Path, private val json: JsonMapper) : DraftRecorder {
    private var recordFile: Path? = null

    override fun recordHeader(header: DraftHeader): Outcome<Unit> {
        val made: Outcome<Unit> = writing(directory) { Files.createDirectories(directory) }
        if (made is Outcome.Failure) return made
        val file: Path = directory.resolve(recordFileNameOf(header.start, header.candidate, header.prompt))
        val created: Outcome<Unit> = writing(file) {
            Files.writeString(file, lineOf(headerNode(header)), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)
        }
        if (created is Outcome.Success) recordFile = file
        return created
    }

    override fun recordEntry(entry: DraftEntry): Outcome<Unit> = append(entryNode(entry))

    override fun recordEnd(end: DraftingRunEnd): Outcome<Unit> = append(endNode(end))

    private fun append(node: ObjectNode): Outcome<Unit> {
        val noHeader = DraftingFailure.RecordUnwritable(directory.toString(), "no header recorded yet")
        val file: Path = recordFile ?: return Outcome.Failure(noHeader)
        return writing(file) { Files.writeString(file, lineOf(node), StandardOpenOption.APPEND) }
    }

    private fun lineOf(node: ObjectNode): String = json.writeValueAsString(node) + "\n"

    private fun headerNode(header: DraftHeader): ObjectNode {
        val node: ObjectNode = json.createObjectNode()
            .put("line", "header")
            .put("step", DRAFT_STEP)
            .put("candidate", header.candidate.value)
            .put("prompt", header.prompt.value)
            .put("start", header.start.toString())
        node.putObject("parameters")
            .put("maxOutputTokens", header.parameters.maxOutputTokens)
            .put("thinkingLevel", namesByThinkingLevel.getValue(header.parameters.thinkingLevel))
            .put("seed", header.parameters.seed)
            .put("temperature", header.parameters.temperature)
            .put("topP", header.parameters.topP)
        node.set("candidateCap", countNode(header.candidateCap))
        node.set("candidateMost", countNode(header.candidateMost))
        val skipped: ArrayNode = node.putArray("skipped")
        header.skipped.forEach { key: BriefKey -> skipped.add(briefNode(key)) }
        return node
    }

    private fun entryNode(entry: DraftEntry): ObjectNode {
        val node: ObjectNode = briefNode(entry.brief).put("line", "entry")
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
                    .put("failure", answer.failure.javaClass.simpleName)
                    .put("servedModel", (answer.failure as? RunFailure.ServedOtherModel)?.served?.value)
                    .put("usageTokens", (answer.failure as? RunFailure.WithUsage)?.let { tokensOf(it.usage) })
        }
        return node.put("latencyMs", entry.latency.toMillis())
    }

    private fun endNode(end: DraftingRunEnd): ObjectNode {
        val node: ObjectNode = json.createObjectNode().put("line", "end")
        return when (end) {
            DraftingRunEnd.Complete -> node.put("end", "complete").putNull("failure")
            is DraftingRunEnd.Stopped -> node.put("end", "stopped").put("failure", end.failure.javaClass.simpleName)
        }
    }

    private fun briefNode(key: BriefKey): ObjectNode =
        json.createObjectNode().put("wordId", key.wordId).put("fromLessonId", key.fromLessonId)

    private fun countNode(count: RequestsAndTokens): ObjectNode =
        json.createObjectNode().put("requests", count.requests).put("tokens", count.tokens)
}

private fun writing(path: Path, write: () -> Unit): Outcome<Unit> = try {
    write()
    Outcome.Success(Unit)
} catch (ignored: FileAlreadyExistsException) {
    Outcome.Failure(DraftingFailure.RecordUnwritable(path.toString(), "already exists"))
} catch (exception: IOException) {
    Outcome.Failure(
        DraftingFailure.RecordUnwritable(path.toString(), "cannot write: ${exception.javaClass.simpleName}"),
    )
}

private fun tokensOf(usage: RequestEnd): Long? = when (usage) {
    is RequestEnd.WithUsage -> usage.tokens
    RequestEnd.NoUsage -> null
}
