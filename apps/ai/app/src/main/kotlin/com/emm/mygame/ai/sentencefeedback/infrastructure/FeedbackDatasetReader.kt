package com.emm.mygame.ai.sentencefeedback.infrastructure

import com.emm.mygame.ai.contentreview.domain.ContentReviewFailure
import com.emm.mygame.ai.contentreview.domain.DatasetId
import com.emm.mygame.ai.contentreview.domain.ExampleId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackDataset
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackExample
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackLabel
import tools.jackson.core.JacksonException
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

private val fileNamePattern: Regex = Regex("""(.*\S.*)-v([1-9][0-9]*)\.json""")

private val labelsByName: Map<String, FeedbackLabel> =
    mapOf("natural" to FeedbackLabel.Natural, "corrected" to FeedbackLabel.Corrected)

private sealed interface Parsed<out T> {
    data class Read<out T>(val value: T) : Parsed<T>

    data class Refused(val reason: String) : Parsed<Nothing>
}

class FeedbackDatasetReader(private val json: JsonMapper) {
    fun read(file: Path): Outcome<FeedbackDataset> = when (val parsed: Parsed<FeedbackDataset> = datasetIn(file)) {
        is Parsed.Read -> Outcome.Success(parsed.value)
        is Parsed.Refused -> Outcome.Failure(ContentReviewFailure.DatasetUnreadable(file.toString(), parsed.reason))
    }

    private fun datasetIn(file: Path): Parsed<FeedbackDataset> {
        val fileId: DatasetId = idOfFileName(file.fileName?.toString().orEmpty())
            ?: return Parsed.Refused("file name not <name>-v<version>.json")
        val tree: JsonNode = textOf(file)?.let(::treeOrNull)?.takeIf(JsonNode::isObject)
            ?: return Parsed.Refused("unreadable, malformed or not one JSON object")
        val mismatch: String? = idMismatchOf(fileId, tree)
        if (mismatch != null) return Parsed.Refused(mismatch)
        val nodes: JsonNode = tree.get("examples")?.takeIf { node: JsonNode -> node.isArray && !node.isEmpty }
            ?: return Parsed.Refused("missing, empty or not a list: examples")
        return when (val examples: Parsed<List<FeedbackExample>> = examplesOf(nodes)) {
            is Parsed.Read -> Parsed.Read(FeedbackDataset(id = fileId, examples = examples.value))
            is Parsed.Refused -> examples
        }
    }

    private fun treeOrNull(text: String): JsonNode? = try {
        json.readTree(text)
    } catch (ignored: JacksonException) {
        null
    }
}

private fun idMismatchOf(fileId: DatasetId, tree: JsonNode): String? {
    val name: String? = tree.textAt("name")
    val version: Int? = tree.get("version")?.takeIf(JsonNode::isInt)?.intValue()
    return when {
        name != fileId.name -> "name $name is not the file name's ${fileId.name}"
        version != fileId.version -> "version $version is not the file name's ${fileId.version}"
        else -> null
    }
}

private fun examplesOf(nodes: JsonNode): Parsed<List<FeedbackExample>> {
    val examples: List<FeedbackExample> = (0 until nodes.size()).map { index: Int ->
        when (val example: Parsed<FeedbackExample> = exampleOf(nodes.get(index), "examples[$index]")) {
            is Parsed.Read -> example.value
            is Parsed.Refused -> return example
        }
    }
    val twice: ExampleId? = examples.groupBy(FeedbackExample::id).entries
        .firstOrNull { (_, sharing: List<FeedbackExample>) -> sharing.size > 1 }?.key
    return if (twice == null) Parsed.Read(examples) else Parsed.Refused("example id twice: ${twice.value}")
}

private fun exampleOf(node: JsonNode, path: String): Parsed<FeedbackExample> {
    val id: String = node.textAt("id")?.takeIf(String::isNotBlank) ?: return Parsed.Refused("no id at $path")
    val sentence: String = node.textAt("sentence")?.takeIf(String::isNotBlank)
        ?: return Parsed.Refused("no sentence at $path")
    val label: FeedbackLabel = node.textAt("label")?.let(labelsByName::get)
        ?: return Parsed.Refused("no label natural or corrected at $path")
    val list: JsonNode = node.get("references")?.takeIf(JsonNode::isArray)
        ?: return Parsed.Refused("no list of references at $path")
    val references: List<String> = (0 until list.size()).map(list::get)
        .map { reference: JsonNode -> reference.takeIf(JsonNode::isString)?.stringValue().orEmpty() }
        .takeIf { texts: List<String> -> texts.isNotEmpty() && texts.all(String::isNotBlank) }
        ?: return Parsed.Refused("no list of references, each text, at $path")
    return Parsed.Read(FeedbackExample(id = ExampleId(id), sentence = sentence, references = references, label = label))
}

private fun JsonNode.textAt(field: String): String? = get(field)?.takeIf(JsonNode::isString)?.stringValue()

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
