package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.contentreview.domain.RunReport
import com.emm.mygame.ai.contentreview.domain.Verdict
import com.emm.mygame.ai.contentreview.domain.VerdictTally
import com.emm.mygame.ai.contentreview.infrastructure.namesByVerdict
import com.emm.mygame.ai.run.domain.Completeness
import com.emm.mygame.ai.run.domain.IncompleteReason
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunHeader
import com.emm.mygame.ai.run.infrastructure.nameOf

private const val NAME_WIDTH: Int = 22
private const val COUNT_WIDTH: Int = 11
private const val MATRIX_CORNER: String = "label\\answer"

internal fun planTextOf(candidate: ModelId, most: RequestsAndTokens, cap: RequestsAndTokens): List<String> = listOf(
    "most for ${candidate.value}: ${countOf(most)}",
    "cap for ${candidate.value}: ${countOf(cap)}",
)

internal fun reportTextOf(header: RunHeader, report: RunReport): List<String> = listOf(
    "dataset ${report.dataset.name} v${report.dataset.version}",
    "model ${header.candidate.value}",
    "prompt ${header.prompt.value}",
    "day ${header.day}",
) + completenessText(report.completeness) + tallyText(report) + matrixText(report) +
    "matched ${report.matches} of ${report.examples}"

private fun completenessText(completeness: Completeness): List<String> = when (completeness) {
    Completeness.Complete -> listOf("complete")
    is Completeness.Incomplete -> completeness.reasons.map(::incompleteText)
}

private fun incompleteText(reason: IncompleteReason): String = when (reason) {
    is IncompleteReason.RunStopped -> "incomplete: stopped by ${reason.failure}"
    is IncompleteReason.ExamplesWithoutEntry ->
        "incomplete: no entry for ${reason.examples.joinToString(", ") { example -> example.value }}"
}

private fun tallyText(report: RunReport): List<String> {
    val heading: String = "verdict".padEnd(NAME_WIDTH) +
        listOf("labelled", "answered", "matched", "unanswered").joinToString("") { name -> name.padStart(COUNT_WIDTH) }
    return listOf(heading) + Verdict.entries.map { verdict: Verdict ->
        val tally: VerdictTally = report.tally(verdict)
        nameOf(verdict).padEnd(NAME_WIDTH) +
            listOf(tally.labelled, tally.answered, tally.matched, tally.unanswered)
                .joinToString("") { count -> count.toString().padStart(COUNT_WIDTH) }
    }
}

private fun matrixText(report: RunReport): List<String> {
    val widths: List<Int> = Verdict.entries.map { answer -> nameOf(answer).length + 2 }
    val heading: String = MATRIX_CORNER.padEnd(NAME_WIDTH) +
        Verdict.entries.zip(widths).joinToString("") { (answer, width) -> nameOf(answer).padStart(width) }
    return listOf(heading) + Verdict.entries.map { label: Verdict ->
        nameOf(label).padEnd(NAME_WIDTH) + Verdict.entries.zip(widths).joinToString("") { (answer, width) ->
            report.count(label, answer).toString().padStart(width)
        }
    }
}

private fun nameOf(verdict: Verdict): String = namesByVerdict.getValue(verdict)

private fun countOf(count: RequestsAndTokens): String = "${count.requests} requests, ${count.tokens} tokens"
