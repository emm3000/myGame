package com.emm.mygame.ai.contentreview.domain

import com.emm.mygame.ai.run.domain.Completeness
import com.emm.mygame.ai.run.domain.DatasetId
import com.emm.mygame.ai.run.domain.ExampleId
import com.emm.mygame.ai.run.domain.IncompleteReason
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunEnd

class ReviewReport private constructor(
    val dataset: DatasetId,
    val completeness: Completeness,
    private val graded: List<GradedExample>,
) {
    val examples: Int = graded.size

    val matches: Int = graded.count { example -> example.grade == Grade.Match }

    fun tally(verdict: Verdict): VerdictTally = VerdictTally(
        labelled = graded.count { example -> example.label == verdict },
        answered = graded.count { example -> example.answer == verdict },
        matched = graded.count { example -> example.label == verdict && example.grade == Grade.Match },
        unanswered = graded.count { example -> example.label == verdict && example.grade == Grade.Unanswered },
    )

    fun count(label: Verdict, answer: Verdict): Int =
        graded.count { example -> example.label == label && example.answer == answer }

    companion object {
        fun of(dataset: Dataset, record: ReviewRecord): Outcome<ReviewReport> {
            val recordDataset: DatasetId = record.header.dataset
            if (recordDataset != dataset.id) return Outcome.Failure(anotherDataset(recordDataset, dataset.id))
            val exampleIds: Set<ExampleId> = dataset.examples.map(Example::id).toSet()
            val stray: ReviewEntry? = record.entries.firstOrNull { entry -> entry.example !in exampleIds }
            if (stray != null) return Outcome.Failure(ContentReviewFailure.EntryNotInDataset(stray.example))
            val entriesByExample: Map<ExampleId, ReviewEntry> = record.entries.associateBy(ReviewEntry::example)
            val graded: List<GradedExample> = dataset.examples.map { example ->
                GradedExample(label = example.label, grade = gradeOf(example, entriesByExample[example.id]))
            }
            val withoutEntry: List<ExampleId> = exampleIds.filter { id -> id !in entriesByExample }
            return Outcome.Success(ReviewReport(dataset.id, completenessOf(record.end, withoutEntry), graded))
        }
    }
}

private data class GradedExample(val label: Verdict, val grade: Grade) {
    val answer: Verdict?
        get() = when (grade) {
            Grade.Match -> label
            is Grade.Miss -> grade.answer
            Grade.Unanswered -> null
        }
}

private fun gradeOf(example: Example, entry: ReviewEntry?): Grade =
    if (entry == null) Grade.Unanswered else example.grade(entry.answer)

private fun completenessOf(end: RunEnd, withoutEntry: List<ExampleId>): Completeness {
    val reasons: List<IncompleteReason> = listOfNotNull(
        stoppedReasonOf(end),
        if (withoutEntry.isEmpty()) null else IncompleteReason.ExamplesWithoutEntry(withoutEntry),
    )
    return if (reasons.isEmpty()) Completeness.Complete else Completeness.Incomplete(reasons)
}

private fun stoppedReasonOf(end: RunEnd): IncompleteReason? = when (end) {
    RunEnd.Complete -> null
    is RunEnd.Stopped -> IncompleteReason.RunStopped(end.failure)
}

private fun anotherDataset(recordDataset: DatasetId, dataset: DatasetId): ContentReviewFailure =
    ContentReviewFailure.RecordOfAnotherDataset(recordDataset = recordDataset, dataset = dataset)
