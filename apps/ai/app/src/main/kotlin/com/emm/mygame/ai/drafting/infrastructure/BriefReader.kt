package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.drafting.domain.Brief
import com.emm.mygame.ai.drafting.domain.BriefKey
import com.emm.mygame.ai.drafting.domain.DraftingFailure
import com.emm.mygame.ai.drafting.domain.LessonId
import com.emm.mygame.ai.drafting.domain.WordId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.infrastructure.treeOrNull
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

private val briefFields: Set<String> = setOf(
    "wordId",
    "lemma",
    "partOfSpeech",
    "glossEs",
    "definition",
    "frames",
    "fromLessonId",
    "cardWords",
    "frameWords",
)

private class BriefsUnreadable(val reason: String) : Exception(reason)

class BriefReader(private val json: JsonMapper) {
    fun read(file: Path): Outcome<List<Brief>> = try {
        Outcome.Success(briefsIn(textOf(file)))
    } catch (unreadable: BriefsUnreadable) {
        Outcome.Failure(DraftingFailure.BriefsUnreadable(file.toString(), unreadable.reason))
    }

    private fun briefsIn(text: String): List<Brief> {
        val tree: JsonNode = treeOrNull { json.readTree(text) } ?: throw BriefsUnreadable("malformed JSON")
        val refusal: String? = when {
            !tree.isArray -> "not a list of briefs"
            tree.isEmpty -> "no brief"
            else -> null
        }
        if (refusal != null) throw BriefsUnreadable(refusal)
        return tree.values().mapIndexed(::briefOf).also(::requireEachOnce)
    }
}

private fun textOf(file: Path): String = try {
    Files.readString(file)
} catch (ignored: IOException) {
    throw BriefsUnreadable("cannot read the file")
}

private fun requireEachOnce(briefs: List<Brief>) {
    val twice: BriefKey = briefs.map(Brief::key).groupingBy { key: BriefKey -> key }.eachCount()
        .entries.firstOrNull { (_, count: Int) -> count > 1 }?.key ?: return
    throw BriefsUnreadable("${twice.wordId.value} for ${twice.fromLessonId.value} given twice")
}

private fun briefOf(index: Int, node: JsonNode): Brief {
    if (!node.isObject) throw BriefsUnreadable("brief $index: not an object")
    val unknown: String? = node.propertyNames().firstOrNull { name: String -> name !in briefFields }
    if (unknown != null) throw BriefsUnreadable("brief $index: unknown field $unknown")
    val fields = BriefFields(index, node)
    return Brief(
        wordId = WordId(fields.text("wordId")),
        lemma = fields.text("lemma"),
        partOfSpeech = fields.text("partOfSpeech"),
        glossEs = fields.textOrNull("glossEs"),
        definition = fields.textOrNull("definition"),
        frames = fields.texts("frames"),
        fromLessonId = LessonId(fields.text("fromLessonId")),
        cardWords = fields.texts("cardWords"),
        frameWords = fields.texts("frameWords"),
    )
}

private class BriefFields(private val index: Int, private val node: JsonNode) {
    fun text(name: String): String {
        val field: JsonNode = node.path(name)
        if (!field.isString || field.stringValue().isBlank()) throw BriefsUnreadable("brief $index: $name is not text")
        return field.stringValue()
    }

    fun textOrNull(name: String): String? {
        val field: JsonNode = node.path(name)
        if (field.isNull) return null
        if (!field.isString) throw BriefsUnreadable("brief $index: $name is neither text nor null")
        return field.stringValue()
    }

    fun texts(name: String): List<String> {
        val field: JsonNode = node.path(name)
        if (!field.isArray || !field.values().all(JsonNode::isString)) {
            throw BriefsUnreadable("brief $index: $name is not a list of text")
        }
        return field.values().map(JsonNode::stringValue)
    }
}
