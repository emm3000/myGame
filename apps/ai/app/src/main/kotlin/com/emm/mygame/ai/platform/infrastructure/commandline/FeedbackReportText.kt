package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.contentreview.domain.Completeness
import com.emm.mygame.ai.contentreview.domain.IncompleteReason
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.sentencefeedback.domain.BAR_LEAST_GOOD_CORRECTIONS
import com.emm.mygame.ai.sentencefeedback.domain.BAR_LEAST_LEFT_ALONE
import com.emm.mygame.ai.sentencefeedback.domain.BAR_MOST_MISSED
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackRecord
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackReport

internal fun feedbackReportTextOf(record: FeedbackRecord, report: FeedbackReport): List<String> = listOf(
    "dataset ${report.dataset.name} v${report.dataset.version}",
    "model ${record.header.candidate.value}",
    "prompt ${record.header.prompt.value}",
    "day ${record.header.day}",
) + completenessLines(report.completeness) + listOf(
    "missed ${report.missed}, the bar at most $BAR_MOST_MISSED",
    "good corrections ${report.goodCorrections}, the bar at least $BAR_LEAST_GOOD_CORRECTIONS",
    "left alone ${report.leftAlone}, the bar at least $BAR_LEAST_LEFT_ALONE",
    "cached tokens ${cachedTokensOf(record)}",
    if (report.isCleared) "cleared" else "not cleared",
)

private fun completenessLines(completeness: Completeness): List<String> = when (completeness) {
    Completeness.Complete -> listOf("complete")
    is Completeness.Incomplete -> completeness.reasons.map { reason: IncompleteReason ->
        when (reason) {
            is IncompleteReason.RunStopped -> "incomplete: stopped by ${reason.failure}"
            is IncompleteReason.ExamplesWithoutEntry ->
                "incomplete: no entry for ${reason.examples.joinToString(", ") { example -> example.value }}"
        }
    }
}

private fun cachedTokensOf(record: FeedbackRecord): Long = record.entries.sumOf { entry ->
    (entry.answer as? Outcome.Success)?.value?.cachedTokens ?: 0
}
