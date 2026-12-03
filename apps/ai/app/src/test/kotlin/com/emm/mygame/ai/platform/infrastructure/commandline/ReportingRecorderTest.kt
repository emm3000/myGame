package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.contentreview.domain.ContentReviewFailure
import com.emm.mygame.ai.contentreview.domain.RunEnd
import com.emm.mygame.ai.contentreview.domain.RunEntry
import com.emm.mygame.ai.contentreview.domain.RunHeader
import com.emm.mygame.ai.contentreview.domain.RunRecord
import com.emm.mygame.ai.contentreview.domain.RunRecorder
import com.emm.mygame.ai.run.domain.Outcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream
import java.io.PrintStream

private object AcceptingRecorder : RunRecorder {
    override fun recordHeader(header: RunHeader): Outcome<Unit> = Outcome.Success(Unit)

    override fun recordEntry(entry: RunEntry): Outcome<Unit> = Outcome.Success(Unit)

    override fun recordEnd(end: RunEnd): Outcome<Unit> = Outcome.Success(Unit)
}

class ReportingRecorderTest {
    @Test
    fun `a record asked for with no header recorded answers RecordUnwritable instead of throwing`() {
        val recorder = ReportingRecorder(AcceptingRecorder, PrintStream(ByteArrayOutputStream(), true, Charsets.UTF_8))

        val record: Outcome<RunRecord> = recorder.recordEndedBy(RunEnd.Complete)

        assertEquals(
            Outcome.Failure(ContentReviewFailure.RecordUnwritable(file = "the report", reason = "no header recorded")),
            record,
        )
    }
}
