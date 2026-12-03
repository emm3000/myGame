package com.emm.mygame.ai.platform.infrastructure.commandline

import java.io.PrintStream

private const val USAGE: String = "Usage: java -jar myGame-ai.jar run --dataset <path> --prompt <id> --model <id> " +
    "--cap-requests <n> --cap-tokens <n> --retries <n> --max-completion-tokens <n> " +
    "--reasoning-effort <low|medium|high> --seed <n> --temperature <x> --top-p <x> --record-to <directory>"
internal const val EXIT_USAGE: Int = 64

class CommandLine(private val errors: PrintStream, private val run: RunCommand) {
    fun run(arguments: List<String>): Int {
        val command: String = arguments.firstOrNull() ?: return refuse(USAGE)
        if (command == "run") return run.run(arguments.drop(1))
        return refuse("Unknown command: $command\n$USAGE")
    }

    private fun refuse(message: String): Int {
        errors.println(message)
        return EXIT_USAGE
    }
}
