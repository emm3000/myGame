package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.drafting.domain.DraftEntry
import com.emm.mygame.ai.drafting.domain.DraftHeader
import com.emm.mygame.ai.drafting.domain.DraftRecorder
import com.emm.mygame.ai.drafting.domain.DraftingFailure
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.infrastructure.JsonLinesRecord
import tools.jackson.databind.json.JsonMapper
import java.nio.file.Path

class DraftRecording(private val json: JsonMapper, private val draftsFile: DraftsFile) {
    fun to(recordTo: Path, draftsTo: Path): Outcome<DraftRecorder> =
        when (val drafts: Outcome<GrowingDraftsFile> = GrowingDraftsFile.absentAt(draftsTo, draftsFile)) {
            is Outcome.Failure -> drafts
            is Outcome.Success -> {
                val record = JsonLinesRecord(recordTo, json, DraftingFailure::RecordUnwritable)
                Outcome.Success(DraftsThenRecord(drafts.value, JsonLinesDraftRecorder(record)))
            }
        }
}

private class DraftsThenRecord(private val drafts: GrowingDraftsFile, private val record: DraftRecorder) :
    DraftRecorder {
    override fun recordHeader(header: DraftHeader): Outcome<Unit> {
        val created: Outcome<Unit> = drafts.create()
        return if (created is Outcome.Failure) created else record.recordHeader(header)
    }

    override fun recordEntry(entry: DraftEntry): Outcome<Unit> {
        val added: Outcome<Unit> = drafts.add(entry.drafts)
        return if (added is Outcome.Failure) added else record.recordEntry(entry)
    }

    override fun recordEnd(end: RunEnd): Outcome<Unit> = record.recordEnd(end)
}
