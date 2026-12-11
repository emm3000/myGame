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
import kotlin.io.path.listDirectoryEntries

private val oneCharPerByte: Charset = Charsets.ISO_8859_1

internal class RecordLines(private val json: JsonMapper) {
    fun readUnder(directory: Path): Outcome<List<List<JsonNode>>> {
        if (Files.notExists(directory)) return Outcome.Success(emptyList())
        val files: List<Path> = try {
            directory.listDirectoryEntries("*.jsonl").sorted()
        } catch (exception: IOException) {
            return unreadable(directory, "cannot list: ${exception.javaClass.simpleName}")
        }
        val records: MutableList<List<JsonNode>> = mutableListOf()
        for (file: Path in files) {
            when (val read: Outcome<List<JsonNode>> = read(file)) {
                is Outcome.Failure -> return read
                is Outcome.Success -> records += read.value
            }
        }
        return Outcome.Success(records)
    }

    private fun read(file: Path): Outcome<List<JsonNode>> {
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

private fun unreadable(path: Path, reason: String): Outcome.Failure =
    Outcome.Failure(DraftingFailure.RecordUnreadable(path.toString(), reason))
