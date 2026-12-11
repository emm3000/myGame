package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.contentreview.domain.WorksheetRow
import com.emm.mygame.ai.drafting.domain.Draft
import com.emm.mygame.ai.drafting.domain.DraftingFailure
import com.emm.mygame.ai.drafting.domain.GatedDraft
import com.emm.mygame.ai.drafting.domain.LessonId
import com.emm.mygame.ai.drafting.domain.WordId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.infrastructure.treeOrNull
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

private val draftFields: Set<String> = setOf("wordId", "fromLessonId", "frame")
private val rowFields: Set<String> =
    setOf("wordId", "word", "frame", "glossEs", "definition", "anchorFrame", "filledGaps")

private class GatedDraftsUnreadable(val reason: String) : Exception(reason)

class GatedDraftReader(private val json: JsonMapper) {
    fun read(file: Path): Outcome<List<GatedDraft>> = try {
        Outcome.Success(gatedDraftsIn(textOf(file)))
    } catch (unreadable: GatedDraftsUnreadable) {
        Outcome.Failure(DraftingFailure.GatedDraftsUnreadable(file.toString(), unreadable.reason))
    }

    private fun gatedDraftsIn(text: String): List<GatedDraft> {
        val tree: JsonNode = treeOrNull { json.readTree(text) } ?: throw GatedDraftsUnreadable("malformed JSON")
        val refusal: String? = when {
            !tree.isArray -> "not a list of gated drafts"
            tree.isEmpty -> "no gated draft"
            else -> null
        }
        if (refusal != null) throw GatedDraftsUnreadable(refusal)
        return tree.values().mapIndexed(::gatedDraftOf)
    }
}

private fun textOf(file: Path): String = try {
    Files.readString(file)
} catch (ignored: IOException) {
    throw GatedDraftsUnreadable("cannot read the file")
}

private val gatedDraftShapes: List<Set<String>> = listOf(setOf("draft", "failures"), setOf("draft", "row"))

private fun gatedDraftOf(index: Int, node: JsonNode): GatedDraft {
    val element = Fields("element $index", node)
    val names: Set<String> = element.names()
    if (names !in gatedDraftShapes) {
        throw GatedDraftsUnreadable("element $index: neither { draft, failures } nor { draft, row }")
    }
    val draft: Draft = draftOf(Fields("element $index draft", element.objectAt("draft")))
    if ("row" in names) return GatedDraft.Passed(draft, rowOf(index, draft, element.objectAt("row")))
    val failures: List<String> = element.texts("failures")
    if (failures.isEmpty()) throw GatedDraftsUnreadable("element $index: failures is empty")
    return GatedDraft.Failed(draft, failures)
}

private fun draftOf(fields: Fields): Draft {
    fields.requireOnly(draftFields)
    return Draft(
        wordId = WordId(fields.text("wordId")),
        fromLessonId = LessonId(fields.text("fromLessonId")),
        frame = fields.text("frame"),
    )
}

private fun rowOf(index: Int, draft: Draft, node: JsonNode): WorksheetRow {
    val fields = Fields("element $index row", node)
    fields.requireOnly(rowFields)
    val row = WorksheetRow(
        wordId = fields.text("wordId"),
        word = fields.text("word"),
        frame = fields.text("frame"),
        glossEs = fields.textOrNull("glossEs"),
        definition = fields.textOrNull("definition"),
        anchorFrame = fields.text("anchorFrame"),
        filledGaps = fields.texts("filledGaps"),
    )
    if (row.wordId != draft.wordId.value || row.frame != draft.frame) {
        throw GatedDraftsUnreadable("element $index: the row is not its draft's word and frame")
    }
    return row
}

private class Fields(private val where: String, private val node: JsonNode) {
    init {
        if (!node.isObject) throw GatedDraftsUnreadable("$where: not an object")
    }

    fun names(): Set<String> = node.propertyNames().toSet()

    fun requireOnly(allowed: Set<String>) {
        val unknown: String? = names().firstOrNull { name: String -> name !in allowed }
        if (unknown != null) throw GatedDraftsUnreadable("$where: unknown field $unknown")
    }

    fun objectAt(name: String): JsonNode = node.path(name)

    fun text(name: String): String {
        val field: JsonNode = node.path(name)
        if (!field.isString || field.stringValue().isBlank()) throw GatedDraftsUnreadable("$where: $name is not text")
        return field.stringValue()
    }

    fun textOrNull(name: String): String? {
        val field: JsonNode = node.path(name)
        if (field.isNull) return null
        if (!field.isString) throw GatedDraftsUnreadable("$where: $name is neither text nor null")
        return field.stringValue()
    }

    fun texts(name: String): List<String> {
        val field: JsonNode = node.path(name)
        if (!field.isArray || !field.values().all(JsonNode::isString)) {
            throw GatedDraftsUnreadable("$where: $name is not a list of text")
        }
        return field.values().map(JsonNode::stringValue)
    }
}
