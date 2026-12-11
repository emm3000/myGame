package com.emm.mygame.ai.platform.infrastructure.commandline.feedback

import com.emm.mygame.ai.platform.infrastructure.commandline.completenessTextOf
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
) + completenessTextOf(report.completeness) + listOf(
    "missed ${report.missed}, the bar at most $BAR_MOST_MISSED",
    "good corrections ${report.goodCorrections}, the bar at least $BAR_LEAST_GOOD_CORRECTIONS",
    "left alone ${report.leftAlone}, the bar at least $BAR_LEAST_LEFT_ALONE",
    "cached tokens ${cachedTokensOf(record)}",
    if (report.isCleared) "cleared" else "not cleared",
)

private fun cachedTokensOf(record: FeedbackRecord): Long = record.entries.sumOf { entry ->
    (entry.answer as? Outcome.Success)?.value?.cachedTokens ?: 0
}
