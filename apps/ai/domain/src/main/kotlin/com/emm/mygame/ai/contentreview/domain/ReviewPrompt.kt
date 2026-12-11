package com.emm.mygame.ai.contentreview.domain

import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptId

class ReviewPrompt private constructor(val id: PromptId, val template: String) {
    fun render(row: WorksheetRow): String =
        placeholderPattern.replace(template) { match -> rowFieldsByPlaceholder.getValue(match.groupValues[1])(row) }

    companion object {
        fun of(id: PromptId, template: String): Outcome<ReviewPrompt> {
            val notInRow: String? = placeholdersOf(template).firstOrNull { it !in rowFieldsByPlaceholder }
            if (notInRow != null) return Outcome.Failure(ContentReviewFailure.PlaceholderNotInRow(notInRow))
            val isBlank: Boolean = placeholderPattern.replace(template, "").isBlank()
            if (isBlank) return Outcome.Failure(ContentReviewFailure.TemplateBlank)
            return Outcome.Success(ReviewPrompt(id, template))
        }
    }
}

private val placeholderPattern: Regex = Regex("""\{\{([^}]*)}}""")

private val rowFieldsByPlaceholder: Map<String, (WorksheetRow) -> String> = mapOf(
    "wordId" to WorksheetRow::wordId,
    "word" to WorksheetRow::word,
    "frame" to WorksheetRow::frame,
    "glossEs" to { row -> row.glossEs.orEmpty() },
    "definition" to { row -> row.definition.orEmpty() },
    "anchorFrame" to WorksheetRow::anchorFrame,
    "filledGaps" to { row -> row.filledGaps.joinToString("\n") },
)

private fun placeholdersOf(template: String): Sequence<String> =
    placeholderPattern.findAll(template).map { match -> match.groupValues[1] }
