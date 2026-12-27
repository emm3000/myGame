package com.emm.mygame.ai.platform.infrastructure.commandline

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream
import java.io.PrintStream

private val usageLines: List<String> = listOf(
    "Usage: java -jar myGame-ai.jar <command> <flags>",
    "  run --dataset <path> --prompt <id> --model <id> --cap-requests <n> --cap-tokens <n> --retries <n> " +
        "--max-completion-tokens <n> --reasoning-effort <low|medium|high> --seed <n> --temperature <x> --top-p <x>",
    "  draft --briefs <path> --prompt <id> --model <id> --cap-requests <n> --cap-tokens <n> --retries <n> " +
        "--max-output-tokens <n> --thinking-level <low|medium|high> --seed <n> --temperature <x> --top-p <x> " +
        "--drafts-to <file>",
    "  judge --rows <path> --prompt <id> --model <id> --cap-requests <n> --cap-tokens <n> --retries <n> " +
        "--max-completion-tokens <n> --reasoning-effort <low|medium|high> --seed <n> --temperature <x> --top-p <x> " +
        "--record-to <dir> --kept-to <file>",
    "  feedback --dataset <path> --prompt <id> --model <id> --cap-requests <n> --cap-tokens <n> --retries <n> " +
        "--max-completion-tokens <n> --reasoning-effort <low|medium|high> --seed <n> --temperature <x> --top-p <x>",
    "  call --dataset <path> --prompt <id> --model <id> --cap-requests <n> --cap-tokens <n> --retries <n> " +
        "--max-completion-tokens <n> --reasoning-effort <low|medium|high> --seed <n> --temperature <x> --top-p <x>",
    "  serve --prompt <id> --model <id> --cap-requests <n> --cap-tokens <n> --max-completion-tokens <n> " +
        "--reasoning-effort <low|medium|high> --seed <n> --temperature <x> --top-p <x>, " +
        "with PORT and AI_SERVICE_TOKEN set",
)

private class PrintedCommandLine {
    private val printed: ByteArrayOutputStream = ByteArrayOutputStream()
    private val commandLine: CommandLine =
        CommandLine(errors = PrintStream(printed, true, Charsets.UTF_8), commands = emptyMap())

    fun run(arguments: List<String>): Int = commandLine.run(arguments)

    val errors: ByteArray
        get() = printed.toByteArray()
}

class CommandLineUsageTest {
    @Test
    fun `with no command it prints the usage of every command, byte for byte`() {
        val commandLine = PrintedCommandLine()

        val status: Int = commandLine.run(emptyList())

        assertEquals(64, status)
        assertEquals(
            usageLines.joinToString(separator = "\n", postfix = "\n"),
            commandLine.errors.toString(Charsets.UTF_8),
        )
    }

    @Test
    fun `an unknown command prints its name and then the same usage, byte for byte`() {
        val commandLine = PrintedCommandLine()

        val status: Int = commandLine.run(listOf("summon"))

        assertEquals(64, status)
        assertEquals(
            (listOf("Unknown command: summon") + usageLines).joinToString(separator = "\n", postfix = "\n"),
            commandLine.errors.toString(Charsets.UTF_8),
        )
    }
}
