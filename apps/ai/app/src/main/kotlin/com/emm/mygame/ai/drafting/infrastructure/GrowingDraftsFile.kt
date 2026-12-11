package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.drafting.domain.Draft
import com.emm.mygame.ai.drafting.domain.DraftingFailure
import com.emm.mygame.ai.run.domain.Outcome
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

internal class GrowingDraftsFile private constructor(private val file: Path, private val draftsFile: DraftsFile) {
    private val drafts: MutableList<Draft> = mutableListOf()

    fun create(): Outcome<Unit> {
        val directory: Path = file.toAbsolutePath().parent
        try {
            Files.createDirectories(directory)
        } catch (exception: IOException) {
            val reason: String = "cannot make the directory: ${exception.javaClass.simpleName}"
            return Outcome.Failure(DraftingFailure.DraftsUnwritable(directory.toString(), reason))
        }
        return draftsFile.write(file, emptyList())
    }

    fun add(added: List<Draft>): Outcome<Unit> {
        if (added.isEmpty()) return Outcome.Success(Unit)
        drafts += added
        return draftsFile.replace(file, drafts)
    }

    companion object {
        fun absentAt(file: Path, draftsFile: DraftsFile): Outcome<GrowingDraftsFile> {
            if (Files.exists(file)) {
                return Outcome.Failure(DraftingFailure.DraftsUnwritable(file.toString(), "already exists"))
            }
            return Outcome.Success(GrowingDraftsFile(file, draftsFile))
        }
    }
}
