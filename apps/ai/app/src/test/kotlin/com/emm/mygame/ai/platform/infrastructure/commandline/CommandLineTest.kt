package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.platform.infrastructure.commandline.review.ReviewCommandScene
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class CommandLineTest {
    @TempDir
    private lateinit var root: Path

    @Test
    fun `with no command it prints its usage and exits with 64`() {
        val scene = ReviewCommandScene(root)

        val status: Int = scene.command(emptyList())

        assertEquals(64, status)
        assertTrue(scene.errors.startsWith("Usage: "))
    }

    @Test
    fun `an unknown command is named and exits with 64`() {
        val scene = ReviewCommandScene(root)

        val status: Int = scene.command(listOf("summon"))

        assertEquals(64, status)
        assertTrue(scene.errors.contains("Unknown command: summon"))
    }
}
