package com.emm.mygame.ai.platform.infrastructure.commandline.review

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import java.nio.file.Files
import java.nio.file.Path

class ReviewCommandFlagsTest {
    @TempDir
    private lateinit var root: Path

    @ParameterizedTest
    @ValueSource(
        strings = [
            "--dataset", "--prompt", "--model", "--cap-requests", "--cap-tokens", "--retries",
            "--max-completion-tokens", "--reasoning-effort", "--seed", "--temperature", "--top-p",
        ],
    )
    fun `every flag is required and none has a default`(flag: String) {
        val scene = ReviewCommandScene(root)
        val withoutFlag: Map<String, String> = scene.completeFlags(scene.datasetOf("ok")) - flag

        val status: Int = scene.run(withoutFlag.flatMap { (name: String, value: String) -> listOf(name, value) })

        assertEquals(64, status)
        assertTrue(scene.errors.contains("missing $flag"), scene.errors)
        assertEquals(0, scene.model.requests.size)
        assertTrue(Files.notExists(scene.runs))
    }

    @ParameterizedTest
    @CsvSource(
        "--cap-requests, ten",
        "--cap-requests, 0",
        "--cap-requests, 1001",
        "--cap-tokens, 300001",
        "--cap-tokens, -1",
        "--retries, -1",
        "--retries, one",
        "--retries, 11",
        "--max-completion-tokens, 0",
        "--reasoning-effort, extreme",
        "--seed, 1.5",
        "--temperature, warm",
        "--top-p, NaN",
        "--model, ' '",
        "--prompt, ' '",
    )
    fun `a malformed flag exits 64 naming it and sends nothing`(flag: String, value: String) {
        val scene = ReviewCommandScene(root)

        val status: Int = scene.run(scene.flags(scene.datasetOf("ok"), flag to value))

        assertEquals(64, status)
        assertTrue(scene.errors.contains("malformed $flag"), scene.errors)
        assertEquals(0, scene.model.requests.size)
        assertTrue(Files.notExists(scene.runs))
    }

    @Test
    fun `a flag given twice exits 64 naming it and sends nothing`() {
        val scene = ReviewCommandScene(root)

        val status: Int = scene.run(scene.flags(scene.datasetOf("ok")) + listOf("--seed", "8"))

        assertEquals(64, status)
        assertTrue(scene.errors.contains("--seed given twice"), scene.errors)
        assertEquals(0, scene.model.requests.size)
    }

    @Test
    fun `an unknown flag exits 64 naming it and sends nothing`() {
        val scene = ReviewCommandScene(root)

        val status: Int = scene.run(scene.flags(scene.datasetOf("ok")) + listOf("--judge", "gemini-4-hydrogen"))

        assertEquals(64, status)
        assertTrue(scene.errors.contains("unknown flag --judge"), scene.errors)
        assertEquals(0, scene.model.requests.size)
    }

    @Test
    fun `a flag with no value exits 64 naming it and sends nothing`() {
        val scene = ReviewCommandScene(root)

        val withoutTopP: Map<String, String> = scene.completeFlags(scene.datasetOf("ok")) - "--top-p"
        val arguments: List<String> = withoutTopP.flatMap { (name: String, value: String) -> listOf(name, value) }

        val status: Int = scene.run(arguments + "--top-p")

        assertEquals(64, status)
        assertTrue(scene.errors.contains("--top-p needs a value"), scene.errors)
        assertEquals(0, scene.model.requests.size)
    }
}
