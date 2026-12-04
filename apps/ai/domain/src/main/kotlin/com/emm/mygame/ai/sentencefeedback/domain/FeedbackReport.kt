package com.emm.mygame.ai.sentencefeedback.domain

import com.emm.mygame.ai.contentreview.domain.Completeness
import com.emm.mygame.ai.contentreview.domain.ContentReviewFailure
import com.emm.mygame.ai.contentreview.domain.DatasetId
import com.emm.mygame.ai.contentreview.domain.ExampleId
import com.emm.mygame.ai.contentreview.domain.IncompleteReason
import com.emm.mygame.ai.contentreview.domain.RunEnd
import com.emm.mygame.ai.run.domain.Outcome

const val BAR_MOST_MISSED: Int = 4
const val BAR_LEAST_GOOD_CORRECTIONS: Int = 28
const val BAR_LEAST_LEFT_ALONE: Int = 14

class FeedbackReport private constructor(
    val dataset: DatasetId,
    val completeness: Completeness,
    private val graded: List<FeedbackGrade>,
) {
    val examples: Int = graded.size

    val missed: Int = graded.count { grade -> grade == FeedbackGrade.Missed }

    val goodCorrections: Int = graded.count { grade -> grade == FeedbackGrade.GoodCorrection }

    val leftAlone: Int = graded.count { grade -> grade == FeedbackGrade.LeftAlone }

    val isCleared: Boolean = completeness == Completeness.Complete &&
        missed <= BAR_MOST_MISSED &&
        goodCorrections >= BAR_LEAST_GOOD_CORRECTIONS &&
        leftAlone >= BAR_LEAST_LEFT_ALONE

    companion object {
        fun of(dataset: FeedbackDataset, record: FeedbackRecord): Outcome<FeedbackReport> {
            val recordDataset: DatasetId = record.header.dataset
            if (recordDataset != dataset.id) {
                return Outcome.Failure(ContentReviewFailure.RecordOfAnotherDataset(recordDataset, dataset.id))
            }
            val exampleIds: Set<ExampleId> = dataset.examples.map(FeedbackExample::id).toSet()
            val stray: FeedbackEntry? = record.entries.firstOrNull { entry -> entry.example !in exampleIds }
            if (stray != null) return Outcome.Failure(SentenceFeedbackFailure.EntryNotInDataset(stray.example))
            val entriesByExample: Map<ExampleId, FeedbackEntry> = record.entries.associateBy(FeedbackEntry::example)
            val graded: List<FeedbackGrade> = dataset.examples.map { example: FeedbackExample ->
                example.grade(entriesByExample[example.id]?.answer)
            }
            val withoutEntry: List<ExampleId> = dataset.examples.map(FeedbackExample::id)
                .filter { id: ExampleId -> id !in entriesByExample }
            return Outcome.Success(FeedbackReport(dataset.id, completenessOf(record.end, withoutEntry), graded))
        }
    }
}

private fun completenessOf(end: RunEnd, withoutEntry: List<ExampleId>): Completeness {
    val stopped: IncompleteReason? = (end as? RunEnd.Stopped)?.let { IncompleteReason.RunStopped(it.failure) }
    val missing: IncompleteReason? =
        if (withoutEntry.isEmpty()) null else IncompleteReason.ExamplesWithoutEntry(withoutEntry)
    val reasons: List<IncompleteReason> = listOfNotNull(stopped, missing)
    return if (reasons.isEmpty()) Completeness.Complete else Completeness.Incomplete(reasons)
}
