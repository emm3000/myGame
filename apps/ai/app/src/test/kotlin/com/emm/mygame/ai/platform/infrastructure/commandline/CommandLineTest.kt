package com.emm.mygame.ai.platform.infrastructure.commandline

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream
import java.io.PrintStream

class CommandLineTest {
    private val printed: ByteArrayOutputStream = ByteArrayOutputStream()
    private val commandLine: CommandLine = CommandLine(PrintStream(printed, true, Charsets.UTF_8))

    @Test
    fun `with no command it prints its usage and exits with 64`() {
        val status: Int = commandLine.run(emptyList())

        assertEquals(64, status)
        assertTrue(printed.toString(Charsets.UTF_8).startsWith("Usage: "))
    }

    @Test
    fun `an unknown command is named and exits with 64`() {
        val status: Int = commandLine.run(listOf("summon"))

        assertEquals(64, status)
        assertTrue(printed.toString(Charsets.UTF_8).contains("Unknown command: summon"))
    }
}
