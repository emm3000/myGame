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

private val ticketsExample: FeedbackExample = correctedExample(
    id = "tickets",
    sentence = "I need two ticket.",
    references = listOf(
        "I need two tickets.",
        "I need two tickets.",
        "I need a couple of tickets.",
        "I need two tickets for tonight.",
    ),
)

private val libraryExample: FeedbackExample = naturalExample(
    id = "library",
    sentence = "The library opens at nine on weekdays.",
)

class FeedbackReportTest {
    @Test
    fun `a natural answer to a corrected example is missed`() {
        val report: FeedbackReport = reportOf(mapOf(ticketsExample to answered(SentenceFeedback.Natural)))

        assertEquals(Counts(missed = 1, goodCorrections = 0, leftAlone = 0), report.counts())
    }

    @Test
    fun `a correction closer to a reference than its sentence is a good correction`() {
        val closer: SentenceFeedback = SentenceFeedback.Corrected("I need two tickets.")

        val report: FeedbackReport = reportOf(mapOf(ticketsExample to answered(closer)))

        assertEquals(Counts(missed = 0, goodCorrections = 1, leftAlone = 0), report.counts())
    }

    @Test
    fun `a correction as many edits from every reference as its sentence is not good`() {
        val asFar: SentenceFeedback = SentenceFeedback.Corrected("I need two seat.")

        val report: FeedbackReport = reportOf(mapOf(ticketsExample to answered(asFar)))

        assertEquals(Counts(missed = 0, goodCorrections = 0, leftAlone = 0), report.counts())
    }

    @Test
    fun `a natural answer to a natural example is left alone and a correction of it is not`() {
        val changed: SentenceFeedback = SentenceFeedback.Corrected("On weekdays, the library opens at nine.")

        assertEquals(1, reportOf(mapOf(libraryExample to answered(SentenceFeedback.Natural))).counts().leftAlone)
        assertEquals(0, reportOf(mapOf(libraryExample to answered(changed))).counts().leftAlone)
        assertEquals(0, reportOf(mapOf(libraryExample to answered(SentenceFeedback.Unclear))).counts().leftAlone)
    }

    @Test
    fun `an unanswered example counts in no row's favor`() {
        val report: FeedbackReport = reportOf(mapOf(ticketsExample to offSchema(), libraryExample to offSchema()))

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
}

private data class Counts(val missed: Int, val goodCorrections: Int, val leftAlone: Int)

private fun FeedbackReport.counts(): Counts =
    Counts(missed = missed, goodCorrections = goodCorrections, leftAlone = leftAlone)

private fun reportOf(answers: Map<FeedbackExample, Outcome<ModelFeedback>>): FeedbackReport {
    val dataset = FeedbackDataset(id = JFLEG_V1, examples = answers.keys.toList())
    return FeedbackReport.of(dataset, feedbackRecord(answers, RunEnd.Complete))
}

private fun barReport(missed: Int, goodCorrections: Int, leftAlone: Int, end: RunEnd): FeedbackReport {
    val corrected: List<Pair<FeedbackExample, Outcome<ModelFeedback>>> = List(40) { index: Int ->
        val example: FeedbackExample = ticketsExample.copy(id = ExampleId("corrected-$index"))
        val answer: SentenceFeedback = when {
            index < missed -> SentenceFeedback.Natural
            index < missed + goodCorrections -> SentenceFeedback.Corrected("I need two tickets.")
            else -> SentenceFeedback.Unclear
        }
        example to answered(answer)
    }
    val natural: List<Pair<FeedbackExample, Outcome<ModelFeedback>>> = List(20) { index: Int ->
        val example: FeedbackExample = libraryExample.copy(id = ExampleId("natural-$index"))
        example to answered(if (index < leftAlone) SentenceFeedback.Natural else SentenceFeedback.Unclear)
    }
    val answers: Map<FeedbackExample, Outcome<ModelFeedback>> = (corrected + natural).toMap()
    val dataset = FeedbackDataset(id = JFLEG_V1, examples = answers.keys.toList())
    return FeedbackReport.of(dataset, feedbackRecord(answers, end))
}
