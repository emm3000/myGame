package com.emm.mygame.ai.drafting.domain

import com.emm.mygame.ai.contentreview.domain.PromptId
import com.emm.mygame.ai.run.domain.Outcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DraftPromptTest {
    @Test
    fun `a prompt renders each field of the brief in its placeholder, a list one item a line or comma-joined`() {
        val template = "{{lemma}} ({{partOfSpeech}}, {{wordId}}) {{glossEs}} / {{definition}} at {{fromLessonId}}\n" +
            "{{frames}}\ncards: {{cardWords}}\nframe words: {{frameWords}}"

        val rendered: String = draftPromptOf(template).render(briefFor("give"))

        val expected = "give (verb, give) dar / to hand something to someone at home-3\n" +
            "Can you give me the keys?\nI'll give you a call.\ncards: keys, call\nframe words: can, you, me, the"
        assertEquals(expected, rendered)
    }

    @Test
    fun `a brief with no gloss or definition renders them empty`() {
        val brief: Brief = briefFor("give").copy(glossEs = null, definition = null)

        val rendered: String = draftPromptOf("Gloss [{{glossEs}}] definition [{{definition}}]").render(brief)

        assertEquals("Gloss [] definition []", rendered)
    }

    @Test
    fun `a placeholder naming no field of the brief is refused, naming it`() {
        val outcome: Outcome<DraftPrompt> = DraftPrompt.of(PromptId("draft-test"), "Draft {{lemma}} with {{label}}.")

        assertEquals(Outcome.Failure(DraftingFailure.PlaceholderNotInBrief("label")), outcome)
    }

    @Test
    fun `a template with no text beside its placeholders is refused`() {
        val outcome: Outcome<DraftPrompt> = DraftPrompt.of(PromptId("draft-test"), " {{lemma}}\n{{frames}} ")

        assertEquals(Outcome.Failure(DraftingFailure.TemplateBlank), outcome)
    }
}
