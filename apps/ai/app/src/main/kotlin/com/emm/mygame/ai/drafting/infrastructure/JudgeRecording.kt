package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.drafting.domain.Draft
import com.emm.mygame.ai.drafting.domain.DraftingRunEnd
import com.emm.mygame.ai.drafting.domain.JudgeEntry
import com.emm.mygame.ai.drafting.domain.JudgeHeader
import com.emm.mygame.ai.drafting.domain.JudgeRecorder
import com.emm.mygame.ai.run.domain.Outcome
import tools.jackson.databind.json.JsonMapper
import java.nio.file.Path

class JudgeRecording(private val json: JsonMapper, private val draftsFile: DraftsFile) {
    fun to(recordTo: Path, keptTo: Path): JudgeRecorder =
        RecordThenKept(record = JsonLinesJudgeRecorder(recordTo, json), kept = KeptDraftsRecorder(keptTo, draftsFile))
}

private class RecordThenKept(private val record: JudgeRecorder, private val kept: JudgeRecorder) : JudgeRecorder {
    override fun recordHeader(header: JudgeHeader): Outcome<Unit> =
        both(record.recordHeader(header)) { kept.recordHeader(header) }

    override fun recordEntry(entry: JudgeEntry): Outcome<Unit> =
        both(record.recordEntry(entry)) { kept.recordEntry(entry) }

    override fun recordEnd(end: DraftingRunEnd): Outcome<Unit> = both(record.recordEnd(end)) { kept.recordEnd(end) }

    private fun both(first: Outcome<Unit>, second: () -> Outcome<Unit>): Outcome<Unit> =
        if (first is Outcome.Failure) first else second()
}

private class KeptDraftsRecorder(private val file: Path, private val draftsFile: DraftsFile) : JudgeRecorder {
    private val kept: MutableList<Draft> = mutableListOf()

    override fun recordHeader(header: JudgeHeader): Outcome<Unit> = draftsFile.write(file, emptyList())

    override fun recordEntry(entry: JudgeEntry): Outcome<Unit> {
        if (!entry.isKept) return Outcome.Success(Unit)
        kept += entry.draft
        return draftsFile.replace(file, kept)
    }

    override fun recordEnd(end: DraftingRunEnd): Outcome<Unit> = Outcome.Success(Unit)
}
