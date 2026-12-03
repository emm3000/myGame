package com.emm.mygame.ai.contentreview.infrastructure

import com.emm.mygame.ai.contentreview.domain.ContentReviewFailure
import com.emm.mygame.ai.contentreview.domain.Dataset
import com.emm.mygame.ai.contentreview.domain.DatasetId
import com.emm.mygame.ai.contentreview.domain.Example
import com.emm.mygame.ai.contentreview.domain.ExampleId
import com.emm.mygame.ai.contentreview.domain.Verdict
import com.emm.mygame.ai.contentreview.domain.WorksheetRow
import com.emm.mygame.ai.run.domain.Outcome
import tools.jackson.core.JacksonException
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

private val fileNamePattern: Regex = Regex("""(.*\S.*)-v([1-9][0-9]*)\.json""")

private sealed interface Parsed<out T> {
    data class Read<out T>(val value: T) : Parsed<T>

    data class Refused(val reason: String) : Parsed<Nothing>
}

class DatasetReader(private val json: JsonMapper) {

    fun read(file: Path): Outcome<Dataset> = when (val parsed: Parsed<Dataset> = datasetIn(file)) {
        is Parsed.Read -> Outcome.Success(parsed.value)
        is Parsed.Refused -> Outcome.Failure(ContentReviewFailure.DatasetUnreadable(file.toString(), parsed.reason))
    }

    private fun datasetIn(file: Path): Parsed<Dataset> {
        val fileId: DatasetId = idOfFileName(file.fileName?.toString().orEmpty())
            ?: return Parsed.Refused("file name not <name>-v<version>.json")
        val text: String = textOf(file) ?: return Parsed.Refused("unreadable file")
        val tree: JsonNode = treeOrNull(text) ?: return Parsed.Refused("malformed JSON")
        if (!tree.isObject) return Parsed.Refused("not one JSON object")
        return datasetOf(fileId, tree)
    }

    private fun treeOrNull(text: String): JsonNode? = try {
        json.readTree(text)
    } catch (ignored: JacksonException) {
        null
    }
}

private fun idOfFileName(fileName: String): DatasetId? {
    val match: MatchResult = fileNamePattern.matchEntire(fileName) ?: return null
    val version: Int = match.groupValues[2].toIntOrNull() ?: return null
    return DatasetId(name = match.groupValues[1], version = version)
}

private fun textOf(file: Path): String? = try {
    Files.readString(file)
} catch (ignored: IOException) {
    null
}

private fun datasetOf(fileId: DatasetId, tree: JsonNode): Parsed<Dataset> {
    val name: String = tree.textAt("name") ?: return notText("name")
    if (name != fileId.name) return Parsed.Refused("name $name is not the file name's ${fileId.name}")
    val version: Int = tree.wholeNumberAt("version") ?: return Parsed.Refused("missing or not a whole number: version")
    if (version != fileId.version) return Parsed.Refused("version $version is not the file name's ${fileId.version}")
    val nodes: JsonNode = tree.get("examples")?.takeIf(JsonNode::isArray)
        ?: return Parsed.Refused("missing or not a list: examples")
    if (nodes.isEmpty) return Parsed.Refused("no examples")
    return when (val examples: Parsed<List<Example>> = examplesOf(nodes)) {
        is Parsed.Read -> Parsed.Read(Dataset(id = fileId, examples = examples.value))
        is Parsed.Refused -> examples
    }
}

private fun examplesOf(nodes: JsonNode): Parsed<List<Example>> {
    val examples: List<Example> = (0 until nodes.size()).map { index: Int ->
        when (val example: Parsed<Example> = exampleOf(nodes.get(index), "examples[$index]")) {
            is Parsed.Read -> example.value
            is Parsed.Refused -> return example
        }
    }
    val twice: ExampleId? = examples.groupBy(Example::id).entries
        .firstOrNull { (_, sharing: List<Example>) -> sharing.size > 1 }?.key
    return if (twice == null) Parsed.Read(examples) else Parsed.Refused("example id twice: ${twice.value}")
}

private fun exampleOf(node: JsonNode, path: String): Parsed<Example> {
    if (!node.isObject) return Parsed.Refused("not an object: $path")
    val id: String = node.textAt("id") ?: return notText("$path.id")
    if (id.isBlank()) return Parsed.Refused("blank id at $path.id")
    val commit: String = node.textAt("commit") ?: return notText("$path.commit")
    val labelName: String = node.textAt("label") ?: return notText("$path.label")
    val label: Verdict = verdictsByName[labelName]
        ?: return Parsed.Refused("unknown label at $path.label: $labelName")
    return when (val row: Parsed<WorksheetRow> = sourcedRowOf(node, path)) {
        is Parsed.Read -> Parsed.Read(Example(id = ExampleId(id), row = row.value, commit = commit, label = label))
        is Parsed.Refused -> row
    }
}

private fun sourcedRowOf(example: JsonNode, path: String): Parsed<WorksheetRow> {
    val wordId: String = example.textAt("wordId") ?: return notText("$path.wordId")
    val row: WorksheetRow = when (val parsed: Parsed<WorksheetRow> = rowOf(example.get("row"), "$path.row")) {
        is Parsed.Read -> parsed.value
        is Parsed.Refused -> return parsed
    }
    return if (row.wordId == wordId) {
        Parsed.Read(row)
    } else {
        Parsed.Refused("$path.wordId $wordId is not its row's ${row.wordId}")
    }
}

private fun rowOf(node: JsonNode?, path: String): Parsed<WorksheetRow> {
    if (node == null || !node.isObject) return Parsed.Refused("missing or not an object: $path")
    val wordId: String = node.textAt("wordId") ?: return notText("$path.wordId")
    val word: String = node.textAt("word") ?: return notText("$path.word")
    val frame: String = node.textAt("frame") ?: return notText("$path.frame")
    val anchorFrame: String = node.textAt("anchorFrame") ?: return notText("$path.anchorFrame")
    val filledGaps: List<String> = node.textsAt("filledGaps")
        ?: return Parsed.Refused("missing or not a list of text: $path.filledGaps")
    val notTextOrNull: String? = listOf("glossEs", "definition").firstOrNull { field: String ->
        !node.holdsTextOrNull(field)
    }
    if (notTextOrNull != null) return Parsed.Refused("missing or not text or null: $path.$notTextOrNull")
    return Parsed.Read(
        WorksheetRow(
            wordId = wordId,
            word = word,
            frame = frame,
            glossEs = node.textAt("glossEs"),
            definition = node.textAt("definition"),
            anchorFrame = anchorFrame,
            filledGaps = filledGaps,
        ),
    )
}

private fun notText(path: String): Parsed.Refused = Parsed.Refused("missing or not text: $path")

private fun JsonNode.textAt(field: String): String? = get(field)?.takeIf(JsonNode::isString)?.stringValue()

private fun JsonNode.holdsTextOrNull(field: String): Boolean =
    get(field)?.let { value: JsonNode -> value.isString || value.isNull } == true

private fun JsonNode.wholeNumberAt(field: String): Int? = get(field)?.takeIf(JsonNode::isInt)?.intValue()

private fun JsonNode.textsAt(field: String): List<String>? {
    val list: JsonNode = get(field)?.takeIf(JsonNode::isArray) ?: return null
    val items: List<JsonNode> = (0 until list.size()).map(list::get)
    return if (items.all(JsonNode::isString)) items.map(JsonNode::stringValue) else null
}
