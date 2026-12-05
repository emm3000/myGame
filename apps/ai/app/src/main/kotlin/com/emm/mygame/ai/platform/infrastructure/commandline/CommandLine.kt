package com.emm.mygame.ai.platform.infrastructure.commandline

import java.io.PrintStream

private const val USAGE: String = "Usage: java -jar myGame-ai.jar <command> <flags>\n" +
    "  run --dataset <path> --prompt <id> --model <id> --cap-requests <n> --cap-tokens <n> --retries <n> " +
    "--max-completion-tokens <n> --reasoning-effort <low|medium|high> --seed <n> --temperature <x> --top-p <x>\n" +
    "  draft --briefs <path> --prompt <id> --model <id> --cap-requests <n> --cap-tokens <n> --retries <n> " +
    "--max-output-tokens <n> --thinking-level <low|medium|high> --seed <n> --temperature <x> --top-p <x> " +
    "--drafts-to <file>\n" +
    "  judge --rows <path> --prompt <id> --model <id> --cap-requests <n> --cap-tokens <n> --retries <n> " +
    "--max-completion-tokens <n> --reasoning-effort <low|medium|high> --seed <n> --temperature <x> --top-p <x> " +
    "--record-to <dir> --kept-to <file>\n" +
    "  feedback --dataset <path> --prompt <id> --model <id> --cap-requests <n> --cap-tokens <n> --retries <n> " +
    "--max-completion-tokens <n> --reasoning-effort <low|medium|high> --seed <n> --temperature <x> --top-p <x>\n" +
    "  serve --prompt <id> --model <id> --cap-requests <n> --cap-tokens <n> --max-completion-tokens <n> " +
    "--reasoning-effort <low|medium|high> --seed <n> --temperature <x> --top-p <x>, with PORT and AI_SERVICE_TOKEN set"
internal const val EXIT_USAGE: Int = 64

class CommandLine(private val errors: PrintStream, private val commands: Map<String, Command>) {
    fun run(arguments: List<String>): Int {
        val name: String = arguments.firstOrNull() ?: return refuse(USAGE)
        val command: Command = commands[name] ?: return refuse("Unknown command: $name\n$USAGE")
        return command.run(arguments.drop(1))
    }

    private fun refuse(message: String): Int {
        errors.println(message)
        return EXIT_USAGE
    }
}
