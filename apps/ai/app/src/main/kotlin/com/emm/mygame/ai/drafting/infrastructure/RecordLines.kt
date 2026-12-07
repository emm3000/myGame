package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.drafting.domain.DraftingFailure
import com.emm.mygame.ai.run.domain.Outcome
import tools.jackson.core.JacksonException
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.io.IOException
import java.nio.charset.Charset
import java.nio.file.Files
import java.nio.file.Path

private val oneCharPerByte: Charset = Charsets.ISO_8859_1

internal class RecordLines(private val json: JsonMapper) {
    fun read(file: Path): Outcome<List<JsonNode>> {
        val lines: List<String> = try {
            Files.readAllLines(file, oneCharPerByte)
        } catch (ignored: IOException) {
            return unreadable(file, "cannot read the file")
        }
        val nodes: List<JsonNode?> = lines.map(::treeOrNull)
        val unparsable: Int = nodes.dropLast(1).indexOf(null)
        if (unparsable >= 0) return unreadable(file, "line ${unparsable + 1} is not JSON")
        return Outcome.Success(nodes.filterNotNull())
    }

    private fun treeOrNull(line: String): JsonNode? = try {
        json.readTree(line.toByteArray(oneCharPerByte))
    } catch (ignored: JacksonException) {
        null
    }
}

private fun unreadable(file: Path, reason: String): Outcome<List<JsonNode>> =
    Outcome.Failure(DraftingFailure.RecordUnreadable(file.toString(), reason))
