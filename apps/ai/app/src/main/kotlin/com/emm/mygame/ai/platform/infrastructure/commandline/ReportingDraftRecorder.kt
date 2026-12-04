package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.drafting.domain.BriefKey
import com.emm.mygame.ai.drafting.domain.Draft
import com.emm.mygame.ai.drafting.domain.DraftEntry
import com.emm.mygame.ai.drafting.domain.DraftHeader
import com.emm.mygame.ai.drafting.domain.DraftRecorder
import com.emm.mygame.ai.drafting.domain.DraftingRunEnd
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import java.io.PrintStream

internal class ReportingDraftRecorder(private val recorder: DraftRecorder, private val output: PrintStream) :
    DraftRecorder {
    private val _drafts: MutableList<Draft> = mutableListOf()
    val drafts: List<Draft> get() = _drafts

    override fun recordHeader(header: DraftHeader): Outcome<Unit> {
        header.skipped.forEach { key: BriefKey ->
            output.println(
                "skipped ${key.wordId} for ${key.fromLessonId}: drafted before " +
                    "with ${header.prompt.value} on ${header.candidate.value}",
            )
        }
        output.println("most for ${header.candidate.value}: ${countOf(header.candidateMost)}")
        output.println("cap for ${header.candidate.value}: ${countOf(header.candidateCap)}")
        return recorder.recordHeader(header)
    }

    override fun recordEntry(entry: DraftEntry): Outcome<Unit> {
        _drafts += entry.drafts
        return recorder.recordEntry(entry)
    }

    override fun recordEnd(end: DraftingRunEnd): Outcome<Unit> = recorder.recordEnd(end)
}

private fun countOf(count: RequestsAndTokens): String = "${count.requests} requests, ${count.tokens} tokens"
