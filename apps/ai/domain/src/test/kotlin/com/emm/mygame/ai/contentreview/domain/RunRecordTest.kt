package com.emm.mygame.ai.contentreview.domain

import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunHeader
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate

class RunRecordTest {
    @Test
    fun `a record holds one entry for each example at most`() {
        val first: RunEntry = entryOf(example = "home-1", answer = answerOf(Verdict.Ok))
        val again: RunEntry = entryOf(example = "home-1", answer = answerOf(Verdict.Ok))
        val tenOClock: RunHeader = runHeader(start = Instant.parse("2026-12-03T10:00:00Z"), dataset = contentReviewV1())

        assertThrows(IllegalArgumentException::class.java) {
            RunRecord(header = tenOClock, entries = listOf(first, again), end = RunEnd.Complete)
        }
    }

    @Test
    fun `a run's day is the UTC day of its start`() {
        val justBeforeMidnight: RunHeader =
            runHeader(start = Instant.parse("2026-12-03T23:59:59Z"), dataset = contentReviewV1())

        assertEquals(LocalDate.of(2026, 12, 3), justBeforeMidnight.day)
    }
}
