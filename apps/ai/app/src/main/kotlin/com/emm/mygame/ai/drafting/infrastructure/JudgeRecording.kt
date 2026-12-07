package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.drafting.domain.Draft
import com.emm.mygame.ai.drafting.domain.DraftingFailure
import com.emm.mygame.ai.drafting.domain.DraftingRunEnd
import com.emm.mygame.ai.drafting.domain.JudgeEntry
import com.emm.mygame.ai.drafting.domain.JudgeHeader
import com.emm.mygame.ai.drafting.domain.JudgeRecorder
import com.emm.mygame.ai.run.domain.Outcome
import tools.jackson.databind.json.JsonMapper
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

class JudgeRecording(private val json: JsonMapper, private val draftsFile: DraftsFile) {
    fun to(recordTo: Path, keptTo: Path): JudgeRecorder =
        KeptThenRecord(kept = KeptDraftsRecorder(keptTo, draftsFile), record = JsonLinesJudgeRecorder(recordTo, json))
}

private class KeptThenRecord(private val kept: JudgeRecorder, private val record: JudgeRecorder) : JudgeRecorder {
    override fun recordHeader(header: JudgeHeader): Outcome<Unit> =
        both(kept.recordHeader(header)) { record.recordHeader(header) }

    override fun recordEntry(entry: JudgeEntry): Outcome<Unit> =
        both(kept.recordEntry(entry)) { record.recordEntry(entry) }

    override fun recordEnd(end: DraftingRunEnd): Outcome<Unit> = both(kept.recordEnd(end)) { record.recordEnd(end) }

    private fun both(first: Outcome<Unit>, second: () -> Outcome<Unit>): Outcome<Unit> =
        if (first is Outcome.Failure) first else second()
}

private class KeptDraftsRecorder(private val file: Path, private val draftsFile: DraftsFile) : JudgeRecorder {
    private val kept: MutableList<Draft> = mutableListOf()

    override fun recordHeader(header: JudgeHeader): Outcome<Unit> {
        val directory: Path = file.toAbsolutePath().parent
        try {
            Files.createDirectories(directory)
        } catch (exception: IOException) {
            val reason: String = "cannot make the directory: ${exception.javaClass.simpleName}"
            return Outcome.Failure(DraftingFailure.DraftsUnwritable(directory.toString(), reason))
        }
        return draftsFile.write(file, emptyList())
    }

    override fun recordEntry(entry: JudgeEntry): Outcome<Unit> {
        if (!entry.isKept) return Outcome.Success(Unit)
        kept += entry.draft
        return draftsFile.replace(file, kept)
    }

    override fun recordEnd(end: DraftingRunEnd): Outcome<Unit> = Outcome.Success(Unit)
}
