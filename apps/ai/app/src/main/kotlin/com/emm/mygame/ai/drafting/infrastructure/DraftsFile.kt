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
import java.nio.file.StandardOpenOption

class DraftsFile(private val json: JsonMapper) {
    fun write(file: Path, drafts: List<Draft>): Outcome<Unit> {
        val list: ArrayNode = json.createArrayNode()
        drafts.forEach { draft: Draft ->
            list.addObject()
                .put("wordId", draft.wordId)
                .put("fromLessonId", draft.fromLessonId)
                .put("frame", draft.frame)
        }
        return try {
            Files.writeString(file, json.writeValueAsString(list) + "\n", StandardOpenOption.CREATE_NEW)
            Outcome.Success(Unit)
        } catch (ignored: FileAlreadyExistsException) {
            unwritable(file, "already exists")
        } catch (exception: IOException) {
            unwritable(file, "cannot write: ${exception.javaClass.simpleName}")
        }
    }
}

private fun unwritable(file: Path, reason: String): Outcome<Unit> =
    Outcome.Failure(DraftingFailure.DraftsUnwritable(file.toString(), reason))
