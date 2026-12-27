package com.emm.mygame.ai.platform.infrastructure.commandline.feedback

import com.emm.mygame.ai.platform.infrastructure.commandline.completenessTextOf
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackRecord
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackReport

internal fun feedbackReportTextOf(record: FeedbackRecord, report: FeedbackReport): List<String> = listOf(
    "dataset ${report.dataset.name} v${report.dataset.version}",
    "model ${record.header.candidate.value}",
    "prompt ${record.header.prompt.value}",
    "day ${record.header.day}",
) + completenessTextOf(report.completeness) + listOf(
    "missed ${report.missed}, the bar at most ${report.bar.mostMissed}",
    "caught ${report.caught}, ${leastTextOf(report.bar.leastCaught)}",
    "left alone ${report.leftAlone}, ${leastTextOf(report.bar.leastLeftAlone)}",
    "good corrections ${report.goodCorrections}, ${leastTextOf(report.bar.leastGoodCorrections)}",
    "unclear answers to corrected examples ${report.unclearOnCorrected}, no bar",
    "cached tokens ${cachedTokensOf(record)}",
    if (report.isCleared) "cleared" else "not cleared",
)

private fun leastTextOf(least: Int?): String = if (least == null) "no bar" else "the bar at least $least"

private fun cachedTokensOf(record: FeedbackRecord): Long = record.entries.sumOf { entry ->
    (entry.answer as? Outcome.Success)?.value?.cachedTokens ?: 0
}
