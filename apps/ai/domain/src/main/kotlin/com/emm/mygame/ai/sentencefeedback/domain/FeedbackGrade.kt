package com.emm.mygame.ai.sentencefeedback.domain

import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.reading.SentenceReading

enum class FeedbackGrade {
    Missed,
    GoodCorrection,
    OtherCorrection,
    UnclearOnCorrected,
    LeftAlone,
    NoCount,
}

fun FeedbackExample.grade(answer: Outcome<ModelFeedback>?): FeedbackGrade {
    val feedback: SentenceFeedback? = (answer as? Outcome.Success)?.value?.feedback
    return when (label) {
        FeedbackLabel.Corrected -> gradeOfCorrected(feedback)
        FeedbackLabel.Natural ->
            if (feedback == SentenceFeedback.Natural) FeedbackGrade.LeftAlone else FeedbackGrade.NoCount
    }
}

fun FeedbackExample.isCloser(correction: String): Boolean =
    fewestEditsToReferences(correction) < fewestEditsToReferences(sentence)

private fun FeedbackExample.gradeOfCorrected(feedback: SentenceFeedback?): FeedbackGrade = when (feedback) {
    null, SentenceFeedback.Natural -> FeedbackGrade.Missed
    SentenceFeedback.Unclear -> FeedbackGrade.UnclearOnCorrected
    is SentenceFeedback.Corrected ->
        if (isCloser(feedback.correction)) FeedbackGrade.GoodCorrection else FeedbackGrade.OtherCorrection
}

private fun FeedbackExample.fewestEditsToReferences(text: String): Int {
    val reading: SentenceReading = SentenceReading.of(text)
    return references.minOf { reference: String -> reading.editsTo(SentenceReading.of(reference)) }
}
