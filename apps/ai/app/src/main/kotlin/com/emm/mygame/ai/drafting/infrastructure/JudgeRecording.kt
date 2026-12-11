package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.drafting.domain.Draft
import com.emm.mygame.ai.drafting.domain.DraftingFailure
import com.emm.mygame.ai.drafting.domain.JudgeEntry
import com.emm.mygame.ai.drafting.domain.JudgeHeader
import com.emm.mygame.ai.drafting.domain.JudgeRecorder
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.infrastructure.JsonLinesRecord
import tools.jackson.databind.json.JsonMapper
import java.nio.file.Path

class JudgeRecording(private val json: JsonMapper, private val draftsFile: DraftsFile) {
    fun to(recordTo: Path, keptTo: Path): Outcome<JudgeRecorder> =
        when (val kept: Outcome<GrowingDraftsFile> = GrowingDraftsFile.absentAt(keptTo, draftsFile)) {
            is Outcome.Failure -> kept
            is Outcome.Success -> {
                val record = JsonLinesRecord(recordTo, json, DraftingFailure::RecordUnwritable)
                Outcome.Success(KeptThenRecord(kept.value, JsonLinesJudgeRecorder(record)))
            }
        }
}

private class KeptThenRecord(private val kept: GrowingDraftsFile, private val record: JudgeRecorder) : JudgeRecorder {
    override fun recordHeader(header: JudgeHeader): Outcome<Unit> {
        val created: Outcome<Unit> = kept.create()
        return if (created is Outcome.Failure) created else record.recordHeader(header)
    }

    override fun recordEntry(entry: JudgeEntry): Outcome<Unit> {
        val toKeep: List<Draft> = if (entry.isKept) listOf(entry.draft) else emptyList()
        val added: Outcome<Unit> = kept.add(toKeep)
        return if (added is Outcome.Failure) added else record.recordEntry(entry)
    }

    override fun recordEnd(end: RunEnd): Outcome<Unit> = record.recordEnd(end)
}
