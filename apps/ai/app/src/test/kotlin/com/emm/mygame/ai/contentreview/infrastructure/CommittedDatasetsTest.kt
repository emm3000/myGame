package com.emm.mygame.ai.contentreview.infrastructure

import com.emm.mygame.ai.contentreview.domain.Dataset
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.infrastructure.TEST_JSON
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.isDirectory
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.readText

class CommittedDatasetsTest {
    private val datasets: Path = Path.of(System.getProperty("mygame.ai.datasets"))

    @Test
    fun `the datasets carry the CC BY-SA 4 licence of the learning content they copy`() {
        val licence: Path = datasets.resolve("LICENSE.md")

        assertTrue(Files.isRegularFile(licence), "$licence is a file")
        assertTrue(licence.readText().contains("(CC BY-SA 4.0)"), "$licence names CC BY-SA 4.0")
    }

    @Test
    fun `every file under the content review's datasets answers a dataset`() {
        val directory: Path = datasets.resolve("content-review")
        val files: List<Path> = if (directory.isDirectory()) directory.listDirectoryEntries().sorted() else emptyList()

        val failures: List<Outcome<Dataset>> =
            files.map(DatasetReader(TEST_JSON)::read).filterIsInstance<Outcome.Failure>()

        assertEquals(emptyList<Outcome<Dataset>>(), failures)
    }
}
