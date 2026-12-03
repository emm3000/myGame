package com.emm.mygame.ai.contentreview.infrastructure

import com.emm.mygame.ai.contentreview.domain.ContentReviewFailure
import com.emm.mygame.ai.contentreview.domain.Prompt
import com.emm.mygame.ai.contentreview.domain.PromptId
import com.emm.mygame.ai.run.domain.Outcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Path
import java.security.MessageDigest
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.nameWithoutExtension
import kotlin.io.path.readBytes

class PromptReaderTest {
    private val reader: PromptReader = PromptReader(PromptReaderTest::class.java.classLoader)

    private val pinnedSha256ById: Map<String, String> = mapOf(
        "content-review-1" to "869a64c9a4cf3870953658180945e6d5e103e38c4bcc6ab54c190b47faf624a8",
    )

    private fun templateOf(id: String): String? = (reader.read(PromptId(id)) as? Outcome.Success)?.value?.template

    @Test
    fun `each prompt file holds the SHA-256 pinned under its id, so an edit needs a new id`() {
        val directory: Path = Path.of(checkNotNull(reader.javaClass.classLoader.getResource("prompts")).toURI())

        val sha256ById: Map<String, String> = directory.listDirectoryEntries("*.txt").associate { file: Path ->
            file.nameWithoutExtension to MessageDigest.getInstance("SHA-256").digest(file.readBytes()).toHexString()
        }

        assertEquals(pinnedSha256ById, sha256ById)
    }

    @Test
    fun `content-review-1 carries the row's placeholders and the six verdict names`() {
        val parts: List<String> = listOf(
            "{{word}}",
            "{{frame}}",
            "{{glossEs}}",
            "{{definition}}",
            "{{anchorFrame}}",
            "{{filledGaps}}",
            "ok",
            "gap_fit",
            "card_sense",
            "unadmitted_structure",
            "anchor_frame_copy",
            "not_speech",
        )

        val template: String? = templateOf("content-review-1")

        assertEquals(parts, parts.filter { part: String -> template.orEmpty().contains(part) })
    }

    @Test
    fun `content-review-1 asks for one verdict alone`() {
        val template: String? = templateOf("content-review-1")

        assertEquals(true, template?.contains("Answer with one verdict alone"))
    }

    @Test
    fun `every pinned prompt reads as a prompt under its id`() {
        val ids: List<PromptId> = pinnedSha256ById.keys.map(::PromptId)

        val readIds: List<PromptId?> = ids.map { id: PromptId -> (reader.read(id) as? Outcome.Success)?.value?.id }

        assertEquals(ids, readIds)
    }

    @Test
    fun `an unknown prompt id answers a failure naming it`() {
        val outcome: Outcome<Prompt> = reader.read(PromptId("content-review-0"))

        assertEquals(Outcome.Failure(ContentReviewFailure.PromptUnknown(PromptId("content-review-0"))), outcome)
    }

    @Test
    fun `an id naming a path or an extension answers a failure naming it`() {
        val ids: List<PromptId> =
            listOf("../prompts/content-review-1", "content-review-1.txt", "Content-Review-1").map(::PromptId)

        val outcomes: List<Outcome<Prompt>> = ids.map(reader::read)

        assertEquals(ids.map { id: PromptId -> Outcome.Failure(ContentReviewFailure.PromptUnknown(id)) }, outcomes)
    }
}
