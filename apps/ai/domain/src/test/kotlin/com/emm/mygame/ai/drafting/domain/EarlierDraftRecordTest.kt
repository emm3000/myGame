package com.emm.mygame.ai.drafting.domain

import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.PromptId
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class EarlierDraftRecordTest {
    private val prompt = PromptId("draft-later-frame-1")
    private val candidate = ModelId("gemini-4-hydrogen")
    private val drafted: Set<BriefKey> = setOf(BriefKey(WordId("give"), LessonId("home-3")))

    @Test
    fun `a record of the run's prompt and model drafted its briefs for the run`() {
        assertEquals(drafted, EarlierDraftRecord(prompt, candidate, drafted).draftedFor(prompt, candidate))
    }

    @Test
    fun `a record of another prompt or another model drafted nothing for the run`() {
        val others: List<EarlierDraftRecord> = listOf(
            EarlierDraftRecord(PromptId("draft-later-frame-2"), candidate, drafted),
            EarlierDraftRecord(prompt, ModelId("gemini-4-helium"), drafted),
        )

        val draftedForRun: List<Set<BriefKey>> =
            others.map { other: EarlierDraftRecord -> other.draftedFor(prompt, candidate) }

        assertEquals(List(others.size) { emptySet<BriefKey>() }, draftedForRun)
    }
}
