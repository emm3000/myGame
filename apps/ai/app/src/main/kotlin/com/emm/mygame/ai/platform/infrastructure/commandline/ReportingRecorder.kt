package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.contentreview.domain.ContentReviewFailure
import com.emm.mygame.ai.contentreview.domain.RunEnd
import com.emm.mygame.ai.contentreview.domain.RunEntry
import com.emm.mygame.ai.contentreview.domain.RunHeader
import com.emm.mygame.ai.contentreview.domain.RunRecord
import com.emm.mygame.ai.contentreview.domain.RunRecorder
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import java.io.PrintStream

internal class ReportingRecorder(private val recorder: RunRecorder, private val output: PrintStream) : RunRecorder {
    private var header: RunHeader? = null
    private val entries: MutableList<RunEntry> = mutableListOf()

    override fun recordHeader(header: RunHeader): Outcome<Unit> {
        output.println("most for ${header.candidate.value}: ${countOf(header.candidateMost)}")
        output.println("cap for ${header.candidate.value}: ${countOf(header.candidateCap)}")
        this.header = header
        return recorder.recordHeader(header)
    }

    override fun recordEntry(entry: RunEntry): Outcome<Unit> {
        entries += entry
        return recorder.recordEntry(entry)
    }

    override fun recordEnd(end: RunEnd): Outcome<Unit> = recorder.recordEnd(end)

    fun recordEndedBy(end: RunEnd): Outcome<RunRecord> {
        val recordedHeader: RunHeader = header ?: return Outcome.Failure(noHeader)
        return Outcome.Success(RunRecord(header = recordedHeader, entries = entries, end = end))
    }
}

private val noHeader: ContentReviewFailure =
    ContentReviewFailure.RecordUnwritable(file = "the report", reason = "no header recorded")

private fun countOf(count: RequestsAndTokens): String = "${count.requests} requests, ${count.tokens} tokens"
