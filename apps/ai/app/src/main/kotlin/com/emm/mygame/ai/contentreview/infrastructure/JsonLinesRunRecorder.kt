package com.emm.mygame.ai.contentreview.infrastructure

import com.emm.mygame.ai.contentreview.domain.ModelVerdict
import com.emm.mygame.ai.contentreview.domain.RunEnd
import com.emm.mygame.ai.contentreview.domain.RunEntry
import com.emm.mygame.ai.contentreview.domain.RunHeader
import com.emm.mygame.ai.contentreview.domain.RunRecorder
import com.emm.mygame.ai.contentreview.domain.Verdict
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestEnd
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunFailure
import tools.jackson.databind.node.ObjectNode
import tools.jackson.databind.json.JsonMapper
import java.io.IOException
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val startToTheSecond: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC)

class JsonLinesRunRecorder(private val directory: Path, private val json: JsonMapper) : RunRecorder {
    private var recordFile: Path? = null

    override fun recordHeader(header: RunHeader): Outcome<Unit> {
        val made: Outcome<Unit> = madeDirectory(directory)
        if (made is Outcome.Failure) return made
        val file: Path = directory.resolve(fileNameOf(header))
        val created: Outcome<Unit> = writing(file) {
            Files.writeString(file, lineOf(headerNode(header)), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)
        }
        if (created is Outcome.Success) recordFile = file
        return created
    }

    override fun recordEntry(entry: RunEntry): Outcome<Unit> = append(entryNode(entry))

    override fun recordEnd(end: RunEnd): Outcome<Unit> = append(endNode(end))

    private fun append(node: ObjectNode): Outcome<Unit> {
        val file: Path = recordFile
            ?: return Outcome.Failure(RunFailure.RecordUnwritable(directory.toString(), "no header recorded yet"))
        return writing(file) { Files.writeString(file, lineOf(node), StandardOpenOption.APPEND) }
    }

    private fun lineOf(node: ObjectNode): String = json.writeValueAsString(node) + "\n"

    private fun headerNode(header: RunHeader): ObjectNode {
        val node: ObjectNode = json.createObjectNode()
            .put("line", "header")
            .put("candidate", header.candidate.value)
            .put("prompt", header.prompt.value)
            .put("start", header.start.toString())
        node.putObject("dataset")
            .put("name", header.dataset.name)
            .put("version", header.dataset.version)
        node.putObject("parameters")
            .put("maxCompletionTokens", header.parameters.maxCompletionTokens)
            .put("reasoningEffort", header.parameters.reasoningEffort.name.lowercase())
            .put("seed", header.parameters.seed)
            .put("temperature", header.parameters.temperature)
            .put("topP", header.parameters.topP)
        node.set("candidateCap", countNode(header.candidateCap))
        node.set("candidateMost", countNode(header.candidateMost))
        return node
    }

    private fun entryNode(entry: RunEntry): ObjectNode {
        val node: ObjectNode = json.createObjectNode()
            .put("line", "entry")
            .put("example", entry.example.value)
        when (val answer: Outcome<ModelVerdict> = entry.answer) {
            is Outcome.Success ->
                node
                    .put("verdict", nameOf(answer.value.verdict))
                    .putNull("failure")
                    .put("servedModel", answer.value.servedModel.value)
                    .put("fingerprint", answer.value.fingerprint)
                    .put("usageTokens", tokensOf(answer.value.usage))
            is Outcome.Failure -> {
                val response: FailedResponse? = responseOf(answer.failure)
                node
                    .putNull("verdict")
                    .put("failure", nameOf(answer.failure))
                    .put("servedModel", response?.servedModel?.value)
                    .putNull("fingerprint")
                    .put("usageTokens", response?.let { failed: FailedResponse -> tokensOf(failed.usage) })
            }
        }
        return node.put("latencyMs", entry.latency.toMillis())
    }

    private fun endNode(end: RunEnd): ObjectNode {
        val node: ObjectNode = json.createObjectNode().put("line", "end")
        return when (end) {
            RunEnd.Complete -> node.put("end", "complete").putNull("failure")
            is RunEnd.Stopped -> node.put("end", "stopped").put("failure", nameOf(end.failure))
        }
    }

    private fun countNode(count: RequestsAndTokens): ObjectNode = json.createObjectNode()
        .put("requests", count.requests)
        .put("tokens", count.tokens)
}

private fun madeDirectory(directory: Path): Outcome<Unit> = try {
    Files.createDirectories(directory)
    Outcome.Success(Unit)
} catch (exception: IOException) {
    Outcome.Failure(
        RunFailure.RecordUnwritable(
            file = directory.toString(),
            reason = "cannot make the directory: ${exception.javaClass.simpleName}",
        ),
    )
}

private fun writing(file: Path, write: () -> Unit): Outcome<Unit> = try {
    write()
    Outcome.Success(Unit)
} catch (ignored: FileAlreadyExistsException) {
    Outcome.Failure(RunFailure.RecordUnwritable(file.toString(), "already exists"))
} catch (exception: IOException) {
    Outcome.Failure(RunFailure.RecordUnwritable(file.toString(), "cannot write: ${exception.javaClass.simpleName}"))
}

private fun fileNameOf(header: RunHeader): String =
    "${startToTheSecond.format(header.start)}-${header.candidate.value.replace('/', '_')}-${header.prompt.value}.jsonl"

private val namesByVerdict: Map<Verdict, String> =
    verdictsByName.entries.associate { (name: String, verdict: Verdict) -> verdict to name }

private fun nameOf(verdict: Verdict): String = namesByVerdict.getValue(verdict)

private fun nameOf(failure: RunFailure): String = failure.javaClass.simpleName

private data class FailedResponse(val servedModel: ModelId?, val usage: RequestEnd)

private fun responseOf(failure: RunFailure): FailedResponse? = when (failure) {
    is RunFailure.ServedOtherModel -> FailedResponse(servedModel = failure.served, usage = failure.usage)
    is RunFailure.AnswerOffSchema -> FailedResponse(servedModel = null, usage = failure.usage)
    is RunFailure.StaleLimits -> FailedResponse(servedModel = null, usage = failure.usage)
    is RunFailure.LimitHeaderUnreadable -> FailedResponse(servedModel = null, usage = failure.usage)
    is RunFailure.ModelNotInLimitTable,
    is RunFailure.JudgeIsCandidate,
    is RunFailure.RequestOverMinuteLimit,
    is RunFailure.CapOverDayLimit,
    is RunFailure.OverCap,
    RunFailure.CountOverflows,
    is RunFailure.CapReached,
    is RunFailure.UsageAboveReservation,
    RunFailure.ReservationAlreadySettled,
    is RunFailure.KeyMissing,
    is RunFailure.RateLimited,
    is RunFailure.ModelGone,
    is RunFailure.ModelUnreachable,
    is RunFailure.RequestRejected,
    is RunFailure.RetryWaitPastLongest,
    is RunFailure.RetriesSpent,
    is RunFailure.PlaceholderNotInRow,
    RunFailure.TemplateBlank,
    is RunFailure.DatasetUnreadable,
    is RunFailure.PromptUnknown,
    is RunFailure.EntryNotInDataset,
    is RunFailure.RecordOfAnotherDataset,
    is RunFailure.RecordUnwritable,
    -> null
}

private fun tokensOf(usage: RequestEnd): Long? = when (usage) {
    is RequestEnd.WithUsage -> usage.tokens
    RequestEnd.NoUsage -> null
}
