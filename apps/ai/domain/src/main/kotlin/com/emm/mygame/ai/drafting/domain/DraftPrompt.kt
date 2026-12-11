package com.emm.mygame.ai.drafting.domain

import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptId

class DraftPrompt private constructor(val id: PromptId, val template: String) {
    fun render(brief: Brief): String =
        placeholderPattern.replace(template) { match -> briefFieldsByPlaceholder.getValue(match.groupValues[1])(brief) }

    companion object {
        fun of(id: PromptId, template: String): Outcome<DraftPrompt> {
            val notInBrief: String? = placeholdersOf(template).firstOrNull { it !in briefFieldsByPlaceholder }
            if (notInBrief != null) return Outcome.Failure(DraftingFailure.PlaceholderNotInBrief(notInBrief))
            val isBlank: Boolean = placeholderPattern.replace(template, "").isBlank()
            if (isBlank) return Outcome.Failure(DraftingFailure.TemplateBlank)
            return Outcome.Success(DraftPrompt(id, template))
        }
    }
}

private val placeholderPattern: Regex = Regex("""\{\{([^}]*)}}""")

private val briefFieldsByPlaceholder: Map<String, (Brief) -> String> = mapOf(
    "wordId" to { brief -> brief.wordId.value },
    "lemma" to Brief::lemma,
    "partOfSpeech" to Brief::partOfSpeech,
    "glossEs" to { brief -> brief.glossEs.orEmpty() },
    "definition" to { brief -> brief.definition.orEmpty() },
    "frames" to { brief -> brief.frames.joinToString("\n") },
    "fromLessonId" to { brief -> brief.fromLessonId.value },
    "cardWords" to { brief -> brief.cardWords.joinToString(", ") },
    "frameWords" to { brief -> brief.frameWords.joinToString(", ") },
)

private fun placeholdersOf(template: String): Sequence<String> =
    placeholderPattern.findAll(template).map { match -> match.groupValues[1] }
