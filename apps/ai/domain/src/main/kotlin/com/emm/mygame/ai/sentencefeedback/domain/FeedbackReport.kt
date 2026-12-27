package com.emm.mygame.ai.sentencefeedback.domain

import com.emm.mygame.ai.run.domain.Completeness
import com.emm.mygame.ai.run.domain.DatasetId
import com.emm.mygame.ai.run.domain.ExampleId
import com.emm.mygame.ai.run.domain.IncompleteReason
import com.emm.mygame.ai.run.domain.RunEnd

class FeedbackReport private constructor(
    val dataset: DatasetId,
    val completeness: Completeness,
    private val graded: List<FeedbackGrade>,
) {
    val bar: FeedbackBar = barOf(dataset)

    val examples: Int = graded.size

    val missed: Int = graded.count { grade -> grade == FeedbackGrade.Missed }

    val goodCorrections: Int = graded.count { grade -> grade == FeedbackGrade.GoodCorrection }

    val caught: Int = graded.count { grade ->
        grade == FeedbackGrade.GoodCorrection || grade == FeedbackGrade.OtherCorrection
    }

    val unclearOnCorrected: Int = graded.count { grade -> grade == FeedbackGrade.UnclearOnCorrected }

    val leftAlone: Int = graded.count { grade -> grade == FeedbackGrade.LeftAlone }

    val isCleared: Boolean = completeness == Completeness.Complete &&
        missed <= bar.mostMissed &&
        caught.reaches(bar.leastCaught) &&
        leftAlone >= bar.leastLeftAlone &&
        goodCorrections.reaches(bar.leastGoodCorrections)

    companion object {
        fun of(dataset: FeedbackDataset, record: FeedbackRecord): FeedbackReport {
            val entriesByExample: Map<ExampleId, FeedbackEntry> = record.entries.associateBy(FeedbackEntry::example)
            val graded: List<FeedbackGrade> = dataset.examples.map { example: FeedbackExample ->
                example.grade(entriesByExample[example.id]?.answer)
            }
            val withoutEntry: List<ExampleId> = dataset.examples.map(FeedbackExample::id)
                .filter { id: ExampleId -> id !in entriesByExample }
            return FeedbackReport(dataset.id, completenessOf(record.end, withoutEntry), graded)
        }
    }
}

private fun Int.reaches(least: Int?): Boolean = least == null || this >= least

private fun completenessOf(end: RunEnd, withoutEntry: List<ExampleId>): Completeness {
    val stopped: IncompleteReason? = (end as? RunEnd.Stopped)?.let { IncompleteReason.RunStopped(it.failure) }
    val missing: IncompleteReason? =
        if (withoutEntry.isEmpty()) null else IncompleteReason.ExamplesWithoutEntry(withoutEntry)
    val reasons: List<IncompleteReason> = listOfNotNull(stopped, missing)
    return if (reasons.isEmpty()) Completeness.Complete else Completeness.Incomplete(reasons)
}
