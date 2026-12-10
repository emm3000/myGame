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
        "content-review-2" to "3fe6324b82ab5d06a4e659b2ac19e6534af4d93dfe9aa3dd862182154d180ad0",
        "draft-later-frame-1" to "42b5c0571c1f3bcfac3208752dc2c9ee7e00d69c06fcb2ae159a2bb92df3a568",
        "sentence-feedback-1" to "cb65cc531809c142489a9bba4e27f167117564393585c8b48194e25e9835c589",
        "sentence-feedback-2" to "7de254af96eb21731181abad28d9dd14178b4893b2b0a61c7becb81c35a99906",
    )

    private fun templateOf(id: String): String? = (reader.read(PromptId(id)) as? Outcome.Success)?.value?.template

    private fun placeholdersOf(template: String): List<String> =
        Regex("""\{\{[^}]*}}""").findAll(template).map { match: MatchResult -> match.value }.toList().sorted()

    private fun nonBlankLinesOf(text: String): List<String> = text.lines().filter(String::isNotBlank)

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
    fun `content-review-2 fills every placeholder content-review-1 fills`() {
        val placeholdersOfOne: List<String> = placeholdersOf(templateOf("content-review-1").orEmpty())

        val placeholdersOfTwo: List<String> = placeholdersOf(templateOf("content-review-2").orEmpty())

        assertEquals(placeholdersOfOne, placeholdersOfTwo)
    }

    @Test
    fun `content-review-2 holds every line of content-review-1 word for word, only their order changed`() {
        val linesOfOne: List<String> = nonBlankLinesOf(templateOf("content-review-1").orEmpty()).sorted()

        val linesOfTwo: List<String> = nonBlankLinesOf(templateOf("content-review-2").orEmpty()).sorted()

        assertEquals(linesOfOne, linesOfTwo)
    }

    @Test
    fun `content-review-2 states every fixed line of content-review-1 before its first placeholder`() {
        val one: String = templateOf("content-review-1").orEmpty()
        val fixedLines: List<String> =
            nonBlankLinesOf(one.substringBefore("{{").substringBeforeLast("\n")) +
                nonBlankLinesOf(one.substringAfterLast("}}"))

        val textBeforeFirstPlaceholder: String = templateOf("content-review-2").orEmpty().substringBefore("{{")

        assertEquals(fixedLines, nonBlankLinesOf(textBeforeFirstPlaceholder).filter(fixedLines::contains))
    }

    @Test
    fun `nothing follows content-review-2's last placeholder but the end of the row`() {
        val template: String? = templateOf("content-review-2")

        assertEquals("\n", template?.substringAfterLast("}}"))
    }

    @Test
    fun `every pinned content review prompt reads as a prompt under its id`() {
        val ids: List<PromptId> =
            pinnedSha256ById.keys.filter { id: String -> id.startsWith("content-review-") }.map(::PromptId)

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
