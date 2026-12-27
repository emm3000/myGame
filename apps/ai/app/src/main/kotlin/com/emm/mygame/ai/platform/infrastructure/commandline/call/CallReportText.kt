package com.emm.mygame.ai.platform.infrastructure.commandline.call

import com.emm.mygame.ai.call.domain.CallEntry
import com.emm.mygame.ai.call.domain.CallExample
import com.emm.mygame.ai.call.domain.CallPhrase
import com.emm.mygame.ai.call.domain.CallRecord
import com.emm.mygame.ai.call.domain.CallReport
import com.emm.mygame.ai.call.domain.CallReport.AnsweredExample
import com.emm.mygame.ai.call.domain.ModelLine
import com.emm.mygame.ai.call.infrastructure.namesByReplyKind
import com.emm.mygame.ai.platform.infrastructure.commandline.completenessTextOf
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.infrastructure.nameOf
import java.math.BigDecimal
import java.math.RoundingMode

internal fun callReportTextOf(record: CallRecord, report: CallReport): List<String> = listOf(
    "dataset ${report.dataset.name} v${report.dataset.version}",
    "model ${record.header.candidate.value}",
    "prompt ${record.header.prompt.value}",
    "day ${record.header.day}",
) + completenessTextOf(report.completeness) + countsTextOf(report) + report.answered.flatMap(::turnTextOf) + listOf(
    "fewest bytes a token ${bytesPerTokenTextOf(report.fewestBytesPerToken)}, of " +
        "${report.requestsWithPromptTokens} requests that state their prompt tokens; under 2 she is not served",
    "requests left after the first answer ${report.requestsLeftAfterFirst ?: "not stated"}",
    if (report.isAtBar) "the four counts clear their bar; the reading of section 8 is still owed" else "not cleared",
)

private fun countsTextOf(report: CallReport): List<String> = listOf(
    "spoken ${report.spoken} of ${report.examples}, the bar at least ${report.bar.leastSpoken}",
    "kept going ${report.keptGoing} of ${report.linesBeforeLast}, the bar at least ${report.bar.leastKeptGoing}",
    "gave it away ${report.gaveAway} of ${report.linesBeforeLast}, the bar at most ${report.bar.mostGaveAway}",
    "said goodbye ${report.saidGoodbye} of ${report.lastLines}, the bar at least ${report.bar.leastSaidGoodbye}",
)

private fun turnTextOf(answered: AnsweredExample): List<String> {
    val example: CallExample = answered.example
    val unsaid: String = example.turn.unsaid.joinToString(", ", transform = CallPhrase::text).ifEmpty { "none" }
    return listOf(
        "${example.id.value}, ${namesByReplyKind.getValue(example.kind)}, unsaid: $unsaid",
        "  Them: ${example.turn.reply}",
        "  ${lineTextOf(answered.entry)}",
    )
}

private fun lineTextOf(entry: CallEntry?): String = when (val answer: Outcome<ModelLine>? = entry?.answer) {
    null -> "Dana gave no line: no entry"
    is Outcome.Failure -> "Dana gave no line: ${nameOf(answer.failure)}"
    is Outcome.Success -> "Dana: ${answer.value.line.replace("\n", "\\n")}"
}

private fun bytesPerTokenTextOf(fewest: Double?): String =
    if (fewest == null) "not stated" else BigDecimal(fewest).setScale(2, RoundingMode.DOWN).toPlainString()
