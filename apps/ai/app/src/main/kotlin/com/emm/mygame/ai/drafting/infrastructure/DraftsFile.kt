package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.drafting.domain.Draft
import com.emm.mygame.ai.drafting.domain.DraftingFailure
import com.emm.mygame.ai.run.domain.Outcome
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ArrayNode
import java.io.IOException
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption

class DraftsFile(private val json: JsonMapper) {
    fun write(file: Path, drafts: List<Draft>): Outcome<Unit> = try {
        Files.writeString(file, textOf(drafts), StandardOpenOption.CREATE_NEW)
        Outcome.Success(Unit)
    } catch (ignored: FileAlreadyExistsException) {
        unwritable(file, "already exists")
    } catch (exception: IOException) {
        unwritable(file, "cannot write: ${exception.javaClass.simpleName}")
    }

    fun replace(file: Path, drafts: List<Draft>): Outcome<Unit> = try {
        val next: Path = file.resolveSibling("${file.fileName}.next")
        Files.writeString(next, textOf(drafts))
        Files.move(next, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        Outcome.Success(Unit)
    } catch (exception: IOException) {
        unwritable(file, "cannot replace: ${exception.javaClass.simpleName}")
    }

    private fun textOf(drafts: List<Draft>): String {
        val list: ArrayNode = json.createArrayNode()
        drafts.forEach { draft: Draft ->
            list.addObject()
                .put("wordId", draft.wordId.value)
                .put("fromLessonId", draft.fromLessonId.value)
                .put("frame", draft.frame)
        }
        return json.writeValueAsString(list) + "\n"
    }
}

private fun unwritable(file: Path, reason: String): Outcome<Unit> =
    Outcome.Failure(DraftingFailure.DraftsUnwritable(file.toString(), reason))
