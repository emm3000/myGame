package com.emm.mygame.ai.run.infrastructure

import com.emm.mygame.ai.run.domain.DatasetId
import com.emm.mygame.ai.run.domain.ExampleId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunFailure
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

private val fileNamePattern: Regex = Regex("""(.*\S.*)-v([1-9][0-9]*)\.json""")

internal class DatasetFile<E, D>(
    private val json: JsonMapper,
    private val exampleOf: (node: JsonNode, path: String) -> Parsed<E>,
    private val idOf: (E) -> ExampleId,
    private val datasetOf: (DatasetId, List<E>) -> D,
) {
    fun read(file: Path): Outcome<D> = when (val parsed: Parsed<D> = datasetIn(file)) {
        is Parsed.Read -> Outcome.Success(parsed.value)
        is Parsed.Refused -> Outcome.Failure(RunFailure.DatasetUnreadable(file.toString(), parsed.reason))
    }

    private fun datasetIn(file: Path): Parsed<D> {
        val fileId: DatasetId = idOfFileName(file.fileName?.toString().orEmpty())
            ?: return Parsed.Refused("file name not <name>-v<version>.json")
        val tree: JsonNode = textOf(file)
            ?.let { text: String -> treeOrNull { json.readTree(text) } }
            ?.takeIf(JsonNode::isObject)
            ?: return Parsed.Refused("unreadable, malformed or not one JSON object")
        val mismatch: String? = idMismatchOf(fileId, tree)
        if (mismatch != null) return Parsed.Refused(mismatch)
        val nodes: JsonNode = tree.get("examples")?.takeIf { node: JsonNode -> node.isArray && !node.isEmpty }
            ?: return Parsed.Refused("missing, empty or not a list: examples")
        return when (val examples: Parsed<List<E>> = examplesOf(nodes)) {
            is Parsed.Read -> Parsed.Read(datasetOf(fileId, examples.value))
            is Parsed.Refused -> examples
        }
    }

    private fun examplesOf(nodes: JsonNode): Parsed<List<E>> {
        val examples: List<E> = when (val parsed: Parsed<List<E>> = allParsed(nodes, "examples", exampleOf)) {
            is Parsed.Read -> parsed.value
            is Parsed.Refused -> return parsed
        }
        val twice: ExampleId? = examples.groupBy(idOf).entries
            .firstOrNull { (_, sharing: List<E>) -> sharing.size > 1 }?.key
        return if (twice == null) Parsed.Read(examples) else Parsed.Refused("example id twice: ${twice.value}")
    }
}

internal fun <T> allParsed(
    nodes: JsonNode,
    path: String,
    parse: (node: JsonNode, path: String) -> Parsed<T>,
): Parsed<List<T>> {
    val values: List<T> = (0 until nodes.size()).map { index: Int ->
        when (val parsed: Parsed<T> = parse(nodes.get(index), "$path[$index]")) {
            is Parsed.Read -> parsed.value
            is Parsed.Refused -> return parsed
        }
    }
    return Parsed.Read(values)
}

internal fun JsonNode.textAt(field: String): String? = get(field)?.takeIf(JsonNode::isString)?.stringValue()

internal fun JsonNode.filledTextAt(field: String): String? = textAt(field)?.takeIf(String::isNotBlank)

internal fun JsonNode.filledTextsAt(field: String): List<String>? {
    val list: JsonNode = get(field)?.takeIf(JsonNode::isArray) ?: return null
    return (0 until list.size()).map(list::get)
        .map { item: JsonNode -> item.takeIf(JsonNode::isString)?.stringValue().orEmpty() }
        .takeIf { texts: List<String> -> texts.all(String::isNotBlank) }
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
