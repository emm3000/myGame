package com.emm.mygame.ai.sentencefeedback.domain

import com.emm.mygame.ai.contentreview.domain.ExampleId
import com.emm.mygame.ai.contentreview.domain.RunEnd
import com.emm.mygame.ai.run.domain.GPT_OSS_120B
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunFailure
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private val reasonExample: FeedbackExample = correctedExample(
    id = "dev-10",
    sentence = "There are several reason.",
    references = listOf(
        "There are several reasons.",
        "There are several reasons.",
        "There are a few reasons.",
        "There are several reasons for this.",
    ),
)

private val demandExample: FeedbackExample = naturalExample(
    id = "dev-25",
    sentence = "Today, MBA students with a background in engineering are in high demand.",
)

class FeedbackReportTest {
    @Test
    fun `a natural answer to a corrected example is missed`() {
        val report: FeedbackReport = reportOf(mapOf(reasonExample to answered(SentenceFeedback.Natural)))

        assertEquals(Counts(missed = 1, goodCorrections = 0, leftAlone = 0), report.counts())
    }

    @Test
    fun `a correction closer to a reference than its sentence is a good correction`() {
        val closer: SentenceFeedback = SentenceFeedback.Corrected("There are several reasons.")

        val report: FeedbackReport = reportOf(mapOf(reasonExample to answered(closer)))

        assertEquals(Counts(missed = 0, goodCorrections = 1, leftAlone = 0), report.counts())
    }

    @Test
    fun `a correction as many edits from every reference as its sentence is not good`() {
        val asFar: SentenceFeedback = SentenceFeedback.Corrected("There is several reason.")

        val report: FeedbackReport = reportOf(mapOf(reasonExample to answered(asFar)))

        assertEquals(Counts(missed = 0, goodCorrections = 0, leftAlone = 0), report.counts())
    }

    @Test
    fun `a natural answer to a natural example is left alone and a correction of it is not`() {
        val changed: SentenceFeedback = SentenceFeedback.Corrected("MBA students are in high demand today.")

        assertEquals(1, reportOf(mapOf(demandExample to answered(SentenceFeedback.Natural))).counts().leftAlone)
        assertEquals(0, reportOf(mapOf(demandExample to answered(changed))).counts().leftAlone)
        assertEquals(0, reportOf(mapOf(demandExample to answered(SentenceFeedback.Unclear))).counts().leftAlone)
    }

    @Test
    fun `an unanswered example counts in no row's favor`() {
        val report: FeedbackReport = reportOf(mapOf(reasonExample to offSchema(), demandExample to offSchema()))

        assertEquals(Counts(missed = 1, goodCorrections = 0, leftAlone = 0), report.counts())
    }

    @Test
    fun `a complete run at the bar's three thresholds clears it`() {
        val report: FeedbackReport = barReport(missed = 4, goodCorrections = 28, leftAlone = 14, end = RunEnd.Complete)

        assertTrue(report.isCleared)
    }

    @Test
    fun `one count past its threshold clears nothing`() {
        assertFalse(barReport(missed = 5, goodCorrections = 28, leftAlone = 14, end = RunEnd.Complete).isCleared)
        assertFalse(barReport(missed = 4, goodCorrections = 27, leftAlone = 14, end = RunEnd.Complete).isCleared)
        assertFalse(barReport(missed = 4, goodCorrections = 28, leftAlone = 13, end = RunEnd.Complete).isCleared)
    }

    @Test
    fun `an incomplete run clears nothing whatever its counts`() {
        val stopped = RunEnd.Stopped(RunFailure.ModelGone(GPT_OSS_120B))

        assertFalse(barReport(missed = 0, goodCorrections = 40, leftAlone = 20, end = stopped).isCleared)
    }

    @Test
    fun `a record of another dataset is refused`() {
        val dataset = FeedbackDataset(id = JFLEG_V1.copy(version = 2), examples = listOf(reasonExample))
        val record: FeedbackRecord = feedbackRecord(mapOf(reasonExample to offSchema()), RunEnd.Complete)

        assertTrue(FeedbackReport.of(dataset, record) is Outcome.Failure)
    }
}

private data class Counts(val missed: Int, val goodCorrections: Int, val leftAlone: Int)

private fun FeedbackReport.counts(): Counts =
    Counts(missed = missed, goodCorrections = goodCorrections, leftAlone = leftAlone)

private fun reportOf(answers: Map<FeedbackExample, Outcome<ModelFeedback>>): FeedbackReport {
    val dataset = FeedbackDataset(id = JFLEG_V1, examples = answers.keys.toList())
    return (FeedbackReport.of(dataset, feedbackRecord(answers, RunEnd.Complete)) as Outcome.Success).value
}

private fun barReport(missed: Int, goodCorrections: Int, leftAlone: Int, end: RunEnd): FeedbackReport {
    val corrected: List<Pair<FeedbackExample, Outcome<ModelFeedback>>> = List(40) { index: Int ->
        val example: FeedbackExample = reasonExample.copy(id = ExampleId("corrected-$index"))
        val answer: SentenceFeedback = when {
            index < missed -> SentenceFeedback.Natural
            index < missed + goodCorrections -> SentenceFeedback.Corrected("There are several reasons.")
            else -> SentenceFeedback.Unclear
        }
        example to answered(answer)
    }
    val natural: List<Pair<FeedbackExample, Outcome<ModelFeedback>>> = List(20) { index: Int ->
        val example: FeedbackExample = demandExample.copy(id = ExampleId("natural-$index"))
        example to answered(if (index < leftAlone) SentenceFeedback.Natural else SentenceFeedback.Unclear)
    }
    val answers: Map<FeedbackExample, Outcome<ModelFeedback>> = (corrected + natural).toMap()
    val dataset = FeedbackDataset(id = JFLEG_V1, examples = answers.keys.toList())
    return (FeedbackReport.of(dataset, feedbackRecord(answers, end)) as Outcome.Success).value
}
