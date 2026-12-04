package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.contentreview.domain.ContentReviewFailure
import com.emm.mygame.ai.contentreview.domain.PromptId
import com.emm.mygame.ai.contentreview.infrastructure.PromptReader
import com.emm.mygame.ai.drafting.domain.DraftPrompt
import com.emm.mygame.ai.run.domain.Outcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DraftPromptReaderTest {
    private val reader = DraftPromptReader(PromptReader(DraftPromptReaderTest::class.java.classLoader))

    private val firstPrompt: DraftPrompt =
        (reader.read(PromptId("draft-later-frame-1")) as Outcome.Success).value

    @Test
    fun `draft-later-frame-1 fills every field a frame needs and asks for three sentences as JSON`() {
        val parts: List<String> = listOf(
            "{{lemma}}",
            "{{partOfSpeech}}",
            "{{glossEs}}",
            "{{definition}}",
            "{{fromLessonId}}",
            "{{frames}}",
            "{{cardWords}}",
            "{{frameWords}}",
            """{"sentences": [""",
        )

        assertEquals(parts, parts.filter(firstPrompt.template::contains))
    }

    @Test
    fun `draft-later-frame-1 states its fixed text before its first placeholder and the brief last`() {
        val template: String = firstPrompt.template
        val fixedText: String = template.substringBefore("{{")

        assertEquals("\n", template.substringAfterLast("}}"))
        assertEquals(true, fixedText.contains("Answer with the three sentences alone"))
    }

    @Test
    fun `two briefs render to prompts sharing the whole fixed text before the first placeholder`() {
        val fixedText: String = firstPrompt.template.substringBefore("{{")

        val give: String = firstPrompt.render(briefNamed("give", "dar"))
        val take: String = firstPrompt.render(briefNamed("take", "tomar"))

        assertEquals(fixedText, give.commonPrefixWith(take).take(fixedText.length))
        assertEquals(true, give.startsWith(fixedText) && take.startsWith(fixedText))
    }

    @Test
    fun `an unknown prompt id answers a failure naming it`() {
        val outcome: Outcome<DraftPrompt> = reader.read(PromptId("draft-later-frame-0"))

        assertEquals(Outcome.Failure(ContentReviewFailure.PromptUnknown(PromptId("draft-later-frame-0"))), outcome)
    }
}
