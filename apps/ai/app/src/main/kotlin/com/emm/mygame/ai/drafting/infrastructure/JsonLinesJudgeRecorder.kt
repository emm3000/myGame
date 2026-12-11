package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.contentreview.domain.ModelVerdict
import com.emm.mygame.ai.contentreview.infrastructure.namesByVerdict
import com.emm.mygame.ai.drafting.domain.DraftingFailure
import com.emm.mygame.ai.drafting.domain.JudgeEntry
import com.emm.mygame.ai.drafting.domain.JudgeHeader
import com.emm.mygame.ai.drafting.domain.JudgeRecorder
import com.emm.mygame.ai.drafting.domain.JudgedBefore
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestEnd
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.infrastructure.tokensOf
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ArrayNode
import tools.jackson.databind.node.ObjectNode
import java.io.IOException
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption

class JsonLinesJudgeRecorder(private val directory: Path, private val json: JsonMapper) : JudgeRecorder {
    private var recordFile: Path? = null

    override fun recordHeader(header: JudgeHeader): Outcome<Unit> {
        val made: Outcome<Unit> = writing(directory) { Files.createDirectories(directory) }
        if (made is Outcome.Failure) return made
        val file: Path = directory.resolve(recordFileNameOf(header.start, header.judge, header.prompt))
        val created: Outcome<Unit> = writing(file) {
            Files.writeString(file, lineOf(headerNode(header)), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)
        }
        if (created is Outcome.Success) recordFile = file
        return created
    }

    override fun recordEntry(entry: JudgeEntry): Outcome<Unit> = append(entryNode(entry))

    override fun recordEnd(end: RunEnd): Outcome<Unit> = append(endNode(end))

    private fun append(node: ObjectNode): Outcome<Unit> {
        val file: Path = checkNotNull(recordFile)
        return writing(file) { Files.writeString(file, lineOf(node), StandardOpenOption.APPEND) }
    }

    private fun lineOf(node: ObjectNode): String = json.writeValueAsString(node) + "\n"

    private fun headerNode(header: JudgeHeader): ObjectNode {
        val node: ObjectNode = json.createObjectNode()
            .put("line", "header")
            .put("step", JUDGE_STEP)
            .put("judge", header.judge.value)
            .put("prompt", header.prompt.value)
            .put("start", header.start.toString())
        node.set("parameters", judgeParametersNodeOf(json, header.parameters))
        node.set("judgeCap", countNode(header.judgeCap))
        node.set("judgeMost", countNode(header.judgeMost))
        val skipped: ArrayNode = node.putArray("skipped")
        header.skipped.forEach { before: JudgedBefore ->
            skipped.addObject()
                .put("wordId", before.frame.wordId)
                .put("frame", before.frame.frame)
                .put("answer", before.answer)
        }
        return node
    }

    private fun entryNode(entry: JudgeEntry): ObjectNode {
        val node: ObjectNode = json.createObjectNode()
            .put("line", "entry")
            .put("wordId", entry.draft.wordId)
            .put("fromLessonId", entry.draft.fromLessonId)
            .put("frame", entry.draft.frame)
            .put("kept", entry.isKept)
        return when (entry) {
            is JudgeEntry.GateFailed -> gateFailedNode(node, entry)
            is JudgeEntry.Judged -> judgedNode(node, entry)
        }
    }

    private fun gateFailedNode(node: ObjectNode, entry: JudgeEntry.GateFailed): ObjectNode {
        val failures: ArrayNode = node.putArray("gateFailures")
        entry.failures.forEach(failures::add)
        return node.putNull("verdict").putNull("failure").putNull("servedModel").putNull("fingerprint")
            .putNull("usageTokens").putNull("latencyMs")
    }

    private fun judgedNode(node: ObjectNode, entry: JudgeEntry.Judged): ObjectNode {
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
                    .put("failure", answer.failure.javaClass.simpleName)
                    .put("servedModel", (answer.failure as? RunFailure.ServedOtherModel)?.served?.value)
                    .putNull("fingerprint")
                    .put("usageTokens", (answer.failure as? RunFailure.AnswerOffSchema)?.let { tokensOf(it.usage) })
        }
        return node.put("latencyMs", entry.latency.toMillis())
    }

    private fun endNode(end: RunEnd): ObjectNode {
        val node: ObjectNode = json.createObjectNode().put("line", "end")
        return when (end) {
            RunEnd.Complete -> node.put("end", "complete").putNull("failure")
            is RunEnd.Stopped -> node.put("end", "stopped").put("failure", end.failure.javaClass.simpleName)
        }
    }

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
