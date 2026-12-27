package com.emm.mygame.ai.call.domain

import com.emm.mygame.ai.run.domain.Completeness
import com.emm.mygame.ai.run.domain.DatasetId
import com.emm.mygame.ai.run.domain.ExampleId
import com.emm.mygame.ai.run.domain.completenessOf

class CallReport private constructor(
    val dataset: DatasetId,
    val completeness: Completeness,
    val answered: List<AnsweredExample>,
) {
    private val graded: List<CallGrade> = answered.map { (example: CallExample, entry: CallEntry?) ->
        example.grade(entry)
    }

    val bar: CallBar = callBar

    val examples: Int = answered.size

    val lastLines: Int = answered.count { (example: CallExample, _) -> example.turn.isLast }

    val linesBeforeLast: Int = examples - lastLines

    val spoken: Int = graded.count(CallGrade::isSpoken)

    val keptGoing: Int = graded.count(CallGrade::isKeptGoing)

    val gaveAway: Int = graded.count(CallGrade::isGivenAway)

    val saidGoodbye: Int = graded.count(CallGrade::isGoodbye)

    val requestsLeftAfterFirst: Long? = answered.firstOrNull()?.entry?.requestsLeft

    val fewestBytesPerToken: Double? = answered.mapNotNull { it.entry?.bytesPerToken }.minOrNull()

    val requestsWithPromptTokens: Int = answered.count { it.entry?.bytesPerToken != null }

    val isAtBar: Boolean = completeness == Completeness.Complete &&
        spoken >= bar.leastSpoken &&
        keptGoing >= bar.leastKeptGoing &&
        gaveAway <= bar.mostGaveAway &&
        saidGoodbye >= bar.leastSaidGoodbye

    data class AnsweredExample(val example: CallExample, val entry: CallEntry?)

    companion object {
        fun of(dataset: CallDataset, record: CallRecord): CallReport {
            val entriesByExample: Map<ExampleId, CallEntry> = record.entries.associateBy(CallEntry::example)
            val answered: List<AnsweredExample> = dataset.examples.map { example: CallExample ->
                AnsweredExample(example, entriesByExample[example.id])
            }
            val withoutEntry: List<ExampleId> = answered.filter { it.entry == null }.map { it.example.id }
            return CallReport(dataset.id, completenessOf(record.end, withoutEntry), answered)
        }
    }
}
