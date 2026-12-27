package com.emm.mygame.ai.sentencefeedback.domain

import com.emm.mygame.ai.run.domain.DatasetId
import com.emm.mygame.ai.run.domain.ExampleId
import com.emm.mygame.ai.run.domain.GPT_OSS_120B
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunFailure
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private val pluralSlip: FeedbackExample = correctedExample(
    id = "tickets",
    sentence = "I need two ticket.",
    references = listOf(
        "I need two tickets.",
        "I need two tickets.",
        "I need a couple of tickets.",
        "I need two tickets for tonight.",
    ),
)

private val fineSentence: FeedbackExample = naturalExample(
    id = "library",
    sentence = "The library opens at nine on weekdays.",
)

class FeedbackReportTest {
    @Test
    fun `a natural answer to a corrected example is missed`() {
        val report: FeedbackReport = reportOf(mapOf(pluralSlip to answered(SentenceFeedback.Natural)))

        assertEquals(Counts(missed = 1), report.counts())
    }

    @Test
    fun `a correction closer to a reference than its sentence is a good correction`() {
        val closer: SentenceFeedback = SentenceFeedback.Corrected("I need two tickets.")

        val report: FeedbackReport = reportOf(mapOf(pluralSlip to answered(closer)))

        assertEquals(Counts(caught = 1, goodCorrections = 1), report.counts())
    }

    @Test
    fun `a correction as many edits from every reference as its sentence is caught and not good`() {
        val asFar: SentenceFeedback = SentenceFeedback.Corrected("I need two seat.")

        val report: FeedbackReport = reportOf(mapOf(pluralSlip to answered(asFar)))

        assertEquals(Counts(caught = 1), report.counts())
    }

    @Test
    fun `an unclear answer is counted on a corrected example and not on a natural one`() {
        val unclear: Outcome<ModelFeedback> = answered(SentenceFeedback.Unclear)

        val report: FeedbackReport = reportOf(mapOf(pluralSlip to unclear, fineSentence to unclear))

        assertEquals(Counts(unclearOnCorrected = 1), report.counts())
    }

    @Test
    fun `a natural answer to a natural example is left alone and a correction of it is not`() {
        val changed: SentenceFeedback = SentenceFeedback.Corrected("On weekdays, the library opens at nine.")

        assertEquals(1, reportOf(mapOf(fineSentence to answered(SentenceFeedback.Natural))).counts().leftAlone)
        assertEquals(0, reportOf(mapOf(fineSentence to answered(changed))).counts().leftAlone)
        assertEquals(0, reportOf(mapOf(fineSentence to answered(SentenceFeedback.Unclear))).counts().leftAlone)
    }

    @Test
    fun `an unanswered example counts in no row's favor`() {
        val report: FeedbackReport = reportOf(mapOf(pluralSlip to offSchema(), fineSentence to offSchema()))

        assertEquals(Counts(missed = 1), report.counts())
    }

    @Test
    fun `a run over jfleg-v4 at its three thresholds clears it, whatever its corrections are`() {
        val atTheBar = Answers(missed = 4, otherCorrections = 28, unclear = 8, leftAlone = 11, changed = 3)

        assertTrue(reportOver(JFLEG_V4, atTheBar).isCleared)
    }

    @Test
    fun `one missed past the bar of jfleg-v4 clears nothing`() {
        val onePast = Answers(missed = 5, otherCorrections = 28, unclear = 7, leftAlone = 11, changed = 3)

        assertFalse(reportOver(JFLEG_V4, onePast).isCleared)
    }

    @Test
    fun `one caught short of the bar of jfleg-v4 clears nothing`() {
        val oneShort = Answers(missed = 4, goodCorrections = 27, unclear = 9, leftAlone = 11, changed = 3)

        assertFalse(reportOver(JFLEG_V4, oneShort).isCleared)
    }

    @Test
    fun `one left alone short of the bar of jfleg-v4 clears nothing`() {
        val oneShort = Answers(missed = 4, goodCorrections = 28, unclear = 8, leftAlone = 10, changed = 4)

        assertFalse(reportOver(JFLEG_V4, oneShort).isCleared)
    }

    @Test
    fun `unclear to every wrong sentence and natural to every right one does not clear jfleg-v4`() {
        assertFalse(reportOver(JFLEG_V4, Answers(unclear = 40, leftAlone = 14)).isCleared)
    }

    @Test
    fun `one kind for every sentence does not clear jfleg-v4`() {
        assertFalse(reportOver(JFLEG_V4, Answers(missed = 40, leftAlone = 14)).isCleared)
        assertFalse(reportOver(JFLEG_V4, Answers(goodCorrections = 40, changed = 14)).isCleared)
        assertFalse(reportOver(JFLEG_V4, Answers(unclear = 40, unclearOnNatural = 14)).isCleared)
    }

    @Test
    fun `counts that clear jfleg-v4 clear no earlier dataset`() {
        val countsOfTheLastRun =
            Answers(missed = 1, goodCorrections = 25, otherCorrections = 8, unclear = 6, leftAlone = 17, changed = 3)

        assertTrue(reportOver(JFLEG_V4, countsOfTheLastRun).isCleared)
        listOf(1, 2, 3).forEach { version: Int ->
            assertFalse(reportOver(DatasetId("jfleg", version), countsOfTheLastRun).isCleared, "jfleg-v$version")
        }
    }

    @Test
    fun `a run over an earlier dataset clears on its 28 good corrections and its 14 left alone`() {
        val atTheBar = Answers(missed = 4, goodCorrections = 28, unclear = 8, leftAlone = 14, changed = 6)

        assertTrue(reportOver(JFLEG_V1, atTheBar).isCleared)
        assertFalse(reportOver(JFLEG_V1, atTheBar.copy(missed = 5, unclear = 7)).isCleared)
        assertFalse(reportOver(JFLEG_V1, atTheBar.copy(goodCorrections = 27, otherCorrections = 1)).isCleared)
        assertFalse(reportOver(JFLEG_V1, atTheBar.copy(leftAlone = 13, changed = 7)).isCleared)
    }

    @Test
    fun `an incomplete run clears nothing whatever its counts`() {
        val stopped = RunEnd.Stopped(RunFailure.ModelGone(GPT_OSS_120B))
        val everyoneRight = Answers(goodCorrections = 40, leftAlone = 14)

        assertFalse(reportOver(JFLEG_V1, everyoneRight, stopped).isCleared)
        assertFalse(reportOver(JFLEG_V4, everyoneRight, stopped).isCleared)
    }
}

private data class Counts(
    val missed: Int = 0,
    val caught: Int = 0,
    val goodCorrections: Int = 0,
    val unclearOnCorrected: Int = 0,
    val leftAlone: Int = 0,
)

private fun FeedbackReport.counts(): Counts = Counts(
    missed = missed,
    caught = caught,
    goodCorrections = goodCorrections,
    unclearOnCorrected = unclearOnCorrected,
    leftAlone = leftAlone,
)

private fun reportOf(answers: Map<FeedbackExample, Outcome<ModelFeedback>>): FeedbackReport {
    val dataset = FeedbackDataset(id = JFLEG_V1, examples = answers.keys.toList())
    return FeedbackReport.of(dataset, feedbackRecord(answers, RunEnd.Complete))
}

private data class Answers(
    val missed: Int = 0,
    val goodCorrections: Int = 0,
    val otherCorrections: Int = 0,
    val unclear: Int = 0,
    val leftAlone: Int = 0,
    val changed: Int = 0,
    val unclearOnNatural: Int = 0,
)

private fun reportOver(dataset: DatasetId, answers: Answers, end: RunEnd = RunEnd.Complete): FeedbackReport {
    val toCorrected: List<SentenceFeedback> =
        List(answers.missed) { SentenceFeedback.Natural } +
            List(answers.goodCorrections) { SentenceFeedback.Corrected("I need two tickets.") } +
            List(answers.otherCorrections) { SentenceFeedback.Corrected("I need two seat.") } +
            List(answers.unclear) { SentenceFeedback.Unclear }
    val toNatural: List<SentenceFeedback> =
        List(answers.leftAlone) { SentenceFeedback.Natural } +
            List(answers.changed) { SentenceFeedback.Corrected("On weekdays, the library opens at nine.") } +
            List(answers.unclearOnNatural) { SentenceFeedback.Unclear }
    val graded: Map<FeedbackExample, Outcome<ModelFeedback>> =
        (answersTo(pluralSlip, toCorrected) + answersTo(fineSentence, toNatural)).toMap()
    return FeedbackReport.of(FeedbackDataset(dataset, graded.keys.toList()), feedbackRecord(graded, end))
}

private fun answersTo(
    example: FeedbackExample,
    answers: List<SentenceFeedback>,
): List<Pair<FeedbackExample, Outcome<ModelFeedback>>> = answers.mapIndexed { index: Int, answer: SentenceFeedback ->
    example.copy(id = ExampleId("${example.id.value}-$index")) to answered(answer)
}
