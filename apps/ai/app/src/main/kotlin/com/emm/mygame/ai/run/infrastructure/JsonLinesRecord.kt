package com.emm.mygame.ai.run.infrastructure

import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.domain.TokenUsage
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.RunHeader
import java.time.Instant
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ObjectNode
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val startToTheSecond: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC)

class JsonLinesRecord(
    private val directory: Path,
    private val json: JsonMapper,
    private val failures: RecordFailures,
) {
    private var recordFile: Path? = null

    fun header(header: RunHeader): Outcome<Unit> =
        header(header.start, header.candidate, header.prompt) { node: ObjectNode -> runHeaderFilled(node, header) }

    fun header(start: Instant, model: ModelId, prompt: PromptId, fill: (ObjectNode) -> ObjectNode): Outcome<Unit> {
        val made: Outcome<Unit> = madeDirectory()
        if (made is Outcome.Failure) return made
        val file: Path = directory.resolve(fileNameOf(start, model, prompt))
        val node: ObjectNode = fill(json.createObjectNode().put("line", "header"))
        val created: Outcome<Unit> = writing(file) {
            Files.writeString(file, lineOf(node), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)
        }
        if (created is Outcome.Success) recordFile = file
        return created
    }

    fun entry(fill: (ObjectNode) -> ObjectNode): Outcome<Unit> =
        line { node: ObjectNode -> fill(node.put("line", "entry")) }

    fun line(fill: (ObjectNode) -> ObjectNode): Outcome<Unit> = append(fill(json.createObjectNode()))

    fun end(end: RunEnd): Outcome<Unit> {
        val node: ObjectNode = json.createObjectNode().put("line", "end")
        return append(
            when (end) {
                RunEnd.Complete -> node.put("end", "complete").putNull("failure")
                is RunEnd.Stopped -> stoppedFilled(node, end.failure)
            },
        )
    }

    private fun append(node: ObjectNode): Outcome<Unit> {
        val file: Path = checkNotNull(recordFile)
        return writing(file) { Files.writeString(file, lineOf(node), StandardOpenOption.APPEND) }
    }

    private fun lineOf(node: ObjectNode): String = json.writeValueAsString(node) + "\n"

    private fun madeDirectory(): Outcome<Unit> = try {
        Files.createDirectories(directory)
        Outcome.Success(Unit)
    } catch (exception: IOException) {
        Outcome.Failure(failures.unwritable(directory.toString(), failures.directoryReasonOf(exception)))
    }

    private fun writing(file: Path, write: () -> Unit): Outcome<Unit> = try {
        write()
        Outcome.Success(Unit)
    } catch (exception: IOException) {
        Outcome.Failure(failures.unwritable(file.toString(), writingReasonOf(exception)))
    }
}

internal fun nameOf(failure: RunFailure): String = failure.javaClass.simpleName

internal fun tokensOf(usage: TokenUsage): Long? = when (usage) {
    is TokenUsage.WithUsage -> usage.tokens
    TokenUsage.NoUsage -> null
}

private fun stoppedFilled(node: ObjectNode, failure: RunFailure): ObjectNode {
    node.put("end", "stopped").put("failure", nameOf(failure))
    if (failure !is RunFailure.RequestRejected) return node
    return node.put("status", failure.status).put("errorCode", failure.errorCode)
}

private fun runHeaderFilled(node: ObjectNode, header: RunHeader): ObjectNode {
    node.put("candidate", header.candidate.value)
        .put("prompt", header.prompt.value)
        .put("start", header.start.toString())
    node.putObject("dataset")
        .put("name", header.dataset.name)
        .put("version", header.dataset.version)
    return node.putParameters(header.parameters)
        .putCount("candidateCap", header.candidateCap)
        .putCount("candidateMost", header.candidateMost)
}

private fun fileNameOf(start: Instant, model: ModelId, prompt: PromptId): String =
    "${startToTheSecond.format(start)}-${model.value.replace('/', '_')}-${prompt.value}.jsonl"
