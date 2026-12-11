package com.emm.mygame.ai.platform.infrastructure.commandline.review

import com.emm.mygame.ai.contentreview.domain.ReviewReport
import com.emm.mygame.ai.contentreview.domain.Verdict
import com.emm.mygame.ai.contentreview.domain.VerdictTally
import com.emm.mygame.ai.contentreview.infrastructure.namesByVerdict
import com.emm.mygame.ai.platform.infrastructure.commandline.completenessTextOf
import com.emm.mygame.ai.run.domain.RunHeader

private const val NAME_WIDTH: Int = 22
private const val COUNT_WIDTH: Int = 11
private const val MATRIX_CORNER: String = "label\\answer"

internal fun reviewReportTextOf(header: RunHeader, report: ReviewReport): List<String> = listOf(
    "dataset ${report.dataset.name} v${report.dataset.version}",
    "model ${header.candidate.value}",
    "prompt ${header.prompt.value}",
    "day ${header.day}",
) + completenessTextOf(report.completeness) + tallyText(report) + matrixText(report) +
    "matched ${report.matches} of ${report.examples}"

private fun tallyText(report: ReviewReport): List<String> {
    val heading: String = "verdict".padEnd(NAME_WIDTH) +
        listOf("labelled", "answered", "matched", "unanswered").joinToString("") { name -> name.padStart(COUNT_WIDTH) }
    return listOf(heading) + Verdict.entries.map { verdict: Verdict ->
        val tally: VerdictTally = report.tally(verdict)
        nameOf(verdict).padEnd(NAME_WIDTH) +
            listOf(tally.labelled, tally.answered, tally.matched, tally.unanswered)
                .joinToString("") { count -> count.toString().padStart(COUNT_WIDTH) }
    }
}

private fun matrixText(report: ReviewReport): List<String> {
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
