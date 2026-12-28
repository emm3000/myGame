package com.emm.mygame.call

import java.io.File
import kotlin.time.Instant
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FinishedCallsFileTest {

    @get:Rule
    val folder: TemporaryFolder = TemporaryFolder()

    private val file: File by lazy { File(folder.root, "calls") }

    private val firstCall: Instant = Instant.parse("2026-12-28T15:00:00Z")

    private val secondCall: Instant = Instant.parse("2026-12-29T15:00:00Z")

    private fun TestScope.finish(at: Instant, target: File = file) {
        FinishedCallsFile(target, StandardTestDispatcher(testScheduler)).add(at)
        runCurrent()
    }

    private fun storedLines(): List<String> =
        if (file.exists()) file.readLines().filter(String::isNotBlank) else emptyList()

    @Test
    fun `each finished call keeps its instant and nothing else, after a restart too`() = runTest {
        finish(firstCall)
        finish(secondCall)

        assertEquals(listOf("finished 2026-12-28T15:00:00Z", "finished 2026-12-29T15:00:00Z"), storedLines())
    }

    @Test
    fun `a line cut short by a dead process does not swallow the next call`() = runTest {
        file.writeText("\nfinished 2026-12-2")

        finish(secondCall)

        assertEquals("finished 2026-12-29T15:00:00Z", storedLines().last())
    }

    @Test
    fun `a phone with no room for the file goes on without it`() = runTest {
        finish(firstCall, target = folder.root)

        assertEquals(emptyList<String>(), storedLines())
    }
}
