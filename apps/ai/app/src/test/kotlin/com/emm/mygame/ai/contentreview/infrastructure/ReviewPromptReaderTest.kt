package com.emm.mygame.ai.contentreview.infrastructure

import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.infrastructure.PromptReader
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Path
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.nameWithoutExtension

class ReviewPromptReaderTest {
    private val reader: ReviewPromptReader =
        ReviewPromptReader(PromptReader(ReviewPromptReaderTest::class.java.classLoader))

    @Test
    fun `every content review prompt file reads as a prompt under its id`() {
        val directory: Path = Path.of(checkNotNull(javaClass.classLoader.getResource("prompts")).toURI())
        val ids: List<PromptId> = directory.listDirectoryEntries("content-review-*.txt")
            .map { file: Path -> PromptId(file.nameWithoutExtension) }

        val readIds: List<PromptId?> = ids.map { id: PromptId -> (reader.read(id) as? Outcome.Success)?.value?.id }

        assertEquals(ids, readIds)
    }
}
