package com.emm.mygame.ai.drafting.domain

import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunFailure
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Duration

class DraftEntryTest {
    private val hydrogen = ModelId("gemini-4-hydrogen")
    private val give = BriefKey(wordId = WordId("give"), fromLessonId = LessonId("home-3"))

    @Test
    fun `each sentence of an answer is a draft of the brief's word for the brief's lesson`() {
        val answer = draftsAnswer(hydrogen, "Give me a minute.", "Can you give her a hand?", "I'll give it back.")

        val drafts: List<Draft> = DraftEntry(give, answer, Duration.ZERO).drafts

        val expected: List<Draft> = listOf(
            Draft(WordId("give"), LessonId("home-3"), "Give me a minute."),
            Draft(WordId("give"), LessonId("home-3"), "Can you give her a hand?"),
            Draft(WordId("give"), LessonId("home-3"), "I'll give it back."),
        )
        assertEquals(expected, drafts)
    }

    @Test
    fun `a sentence given twice in one answer is one draft`() {
        val answer = draftsAnswer(hydrogen, "Give me a minute.", "Give me a minute.", "I'll give it back.")

        val drafts: List<Draft> = DraftEntry(give, answer, Duration.ZERO).drafts

        assertEquals(listOf("Give me a minute.", "I'll give it back."), drafts.map(Draft::frame))
    }

    @Test
    fun `a failed answer holds no draft`() {
        val answer: Outcome<ModelDrafts> = Outcome.Failure(RunFailure.ModelUnreachable(hydrogen))

        val drafts: List<Draft> = DraftEntry(give, answer, Duration.ZERO).drafts

        assertEquals(emptyList<Draft>(), drafts)
    }
}
