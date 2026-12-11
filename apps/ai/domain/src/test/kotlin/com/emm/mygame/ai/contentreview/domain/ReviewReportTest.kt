package com.emm.mygame.ai.contentreview.domain

import com.emm.mygame.ai.run.domain.Completeness
import com.emm.mygame.ai.run.domain.DatasetId
import com.emm.mygame.ai.run.domain.ExampleId
import com.emm.mygame.ai.run.domain.IncompleteReason
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunFailure
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Instant

class ReviewReportTest {
    private val tenOClock: Instant = Instant.parse("2026-12-03T10:00:00Z")

    private val sixGraded: Dataset = Dataset(
        id = contentReviewV1(),
        examples = listOf(
            example(id = "ok-matched", label = Verdict.Ok),
            example(id = "ok-called-card-sense", label = Verdict.Ok),
            example(id = "gap-fit-matched", label = Verdict.GapFit),
            example(id = "gap-fit-called-not-speech", label = Verdict.GapFit),
            example(id = "gap-fit-called-ok", label = Verdict.GapFit),
            example(id = "card-sense-failed", label = Verdict.CardSense),
        ),
    )

    private val sixAnswered: List<ReviewEntry> = listOf(
        entryOf(example = "ok-matched", answer = answerOf(Verdict.Ok)),
        entryOf(example = "ok-called-card-sense", answer = answerOf(Verdict.CardSense)),
        entryOf(example = "gap-fit-matched", answer = answerOf(Verdict.GapFit)),
        entryOf(example = "gap-fit-called-not-speech", answer = answerOf(Verdict.NotSpeech)),
        entryOf(example = "gap-fit-called-ok", answer = answerOf(Verdict.Ok)),
        entryOf(example = "card-sense-failed", answer = unreachable()),
    )

    @Test
    fun `the report holds, for each verdict, the examples labelled with it, the answers giving it and the matches`() {
        val report: ReviewReport = reportOf(sixGraded, completeRecord(sixAnswered))

        assertEquals(
            listOf(
                VerdictTally(labelled = 2, answered = 2, matched = 1, unanswered = 0),
                VerdictTally(labelled = 3, answered = 1, matched = 1, unanswered = 0),
                VerdictTally(labelled = 1, answered = 1, matched = 0, unanswered = 1),
                VerdictTally(labelled = 0, answered = 0, matched = 0, unanswered = 0),
                VerdictTally(labelled = 0, answered = 0, matched = 0, unanswered = 0),
                VerdictTally(labelled = 0, answered = 1, matched = 0, unanswered = 0),
            ),
            Verdict.entries.map(report::tally),
        )
    }

    @Test
    fun `the report counts each label against each answer, six by six`() {
        val report: ReviewReport = reportOf(sixGraded, completeRecord(sixAnswered))

        assertEquals(
            listOf(
                listOf(1, 0, 1, 0, 0, 0),
                listOf(1, 1, 0, 0, 0, 1),
                listOf(0, 0, 0, 0, 0, 0),
                listOf(0, 0, 0, 0, 0, 0),
                listOf(0, 0, 0, 0, 0, 0),
                listOf(0, 0, 0, 0, 0, 0),
            ),
            Verdict.entries.map { label -> Verdict.entries.map { answer -> report.count(label, answer) } },
        )
    }

    @Test
    fun `the report counts the matches over all the examples`() {
        val report: ReviewReport = reportOf(sixGraded, completeRecord(sixAnswered))

        assertEquals(2 to 6, report.matches to report.examples)
    }

    @Test
    fun `an example whose answer failed or that has no entry counts as unanswered under its label, never as ok`() {
        val twoOk: Dataset = Dataset(
            id = contentReviewV1(),
            examples = listOf(
                example(id = "ok-failed", label = Verdict.Ok),
                example(id = "ok-missing", label = Verdict.Ok),
            ),
        )
        val oneFailed: List<ReviewEntry> = listOf(entryOf(example = "ok-failed", answer = unreachable()))

        val report: ReviewReport = reportOf(twoOk, completeRecord(oneFailed))

        assertEquals(VerdictTally(labelled = 2, answered = 0, matched = 0, unanswered = 2), report.tally(Verdict.Ok))
        assertEquals(0 to 2, report.matches to report.examples)
    }

    @Test
    fun `a complete record with an entry for every example makes a complete report`() {
        val report: ReviewReport = reportOf(sixGraded, completeRecord(sixAnswered))

        assertEquals(Completeness.Complete, report.completeness)
    }

    @Test
    fun `a record a failure stopped makes the report incomplete and names the failure`() {
        val dayLimit: RunFailure = RunFailure.RateLimited(ModelId("openai/gpt-oss-120b"), retryAfter = null)
        val stopped: ReviewRecord = record(entries = sixAnswered, end = RunEnd.Stopped(dayLimit))

        val report: ReviewReport = reportOf(sixGraded, stopped)

        assertEquals(Completeness.Incomplete(listOf(IncompleteReason.RunStopped(dayLimit))), report.completeness)
    }

    @Test
    fun `a record lacking an entry for an example of the dataset makes the report incomplete and names the example`() {
        val lastMissing: ReviewRecord = completeRecord(sixAnswered.dropLast(1))

        val report: ReviewReport = reportOf(sixGraded, lastMissing)

        assertEquals(
            Completeness.Incomplete(
                listOf(IncompleteReason.ExamplesWithoutEntry(listOf(ExampleId("card-sense-failed")))),
            ),
            report.completeness,
        )
    }

    @Test
    fun `a stopped record lacking entries names both why it is incomplete`() {
        val cap: RunFailure = RunFailure.CapReached(
            most = RequestsAndTokens(requests = 1, tokens = 3_000),
            left = RequestsAndTokens(requests = 0, tokens = 0),
        )
        val stoppedAfterFour: ReviewRecord = record(entries = sixAnswered.take(4), end = RunEnd.Stopped(cap))

        val report: ReviewReport = reportOf(sixGraded, stoppedAfterFour)

        assertEquals(
            Completeness.Incomplete(
                listOf(
                    IncompleteReason.RunStopped(cap),
                    IncompleteReason.ExamplesWithoutEntry(
                        listOf(ExampleId("gap-fit-called-ok"), ExampleId("card-sense-failed")),
                    ),
                ),
            ),
            report.completeness,
        )
    }

    @Test
    fun `an entry whose example the dataset lacks is refused, never dropped`() {
        val stray: ReviewEntry = entryOf(example = "stray-1", answer = answerOf(Verdict.Ok))

        val outcome: Outcome<ReviewReport> = ReviewReport.of(sixGraded, completeRecord(sixAnswered + stray))

        assertEquals(Outcome.Failure(ContentReviewFailure.EntryNotInDataset(ExampleId("stray-1"))), outcome)
    }

    @Test
    fun `a record of another version of the dataset is refused`() {
        val ofVersionTwo: ReviewRecord = ReviewRecord(
            header = runHeader(start = tenOClock, dataset = DatasetId(name = "content-review", version = 2)),
            entries = sixAnswered,
            end = RunEnd.Complete,
        )

        val outcome: Outcome<ReviewReport> = ReviewReport.of(sixGraded, ofVersionTwo)

        assertEquals(
            Outcome.Failure(
                ContentReviewFailure.RecordOfAnotherDataset(
                    recordDataset = DatasetId(name = "content-review", version = 2),
                    dataset = DatasetId(name = "content-review", version = 1),
                ),
            ),
            outcome,
        )
    }

    @Test
    fun `a record of a dataset of another name is refused`() {
        val ofAnotherName: ReviewRecord = ReviewRecord(
            header = runHeader(start = tenOClock, dataset = DatasetId(name = "other", version = 1)),
            entries = sixAnswered,
            end = RunEnd.Complete,
        )

        val outcome: Outcome<ReviewReport> = ReviewReport.of(sixGraded, ofAnotherName)

        assertEquals(
            Outcome.Failure(
                ContentReviewFailure.RecordOfAnotherDataset(
                    recordDataset = DatasetId(name = "other", version = 1),
                    dataset = DatasetId(name = "content-review", version = 1),
                ),
            ),
            outcome,
        )
    }

    private fun completeRecord(entries: List<ReviewEntry>): ReviewRecord =
        record(entries = entries, end = RunEnd.Complete)

    private fun record(entries: List<ReviewEntry>, end: RunEnd): ReviewRecord = ReviewRecord(
        header = runHeader(start = tenOClock, dataset = contentReviewV1()),
        entries = entries,
        end = end,
    )

    private fun reportOf(dataset: Dataset, record: ReviewRecord): ReviewReport =
        when (val outcome: Outcome<ReviewReport> = ReviewReport.of(dataset, record)) {
            is Outcome.Success -> outcome.value
            is Outcome.Failure -> error("The report was refused: ${outcome.failure}")
        }
}
