package com.emm.mygame.ai.platform.infrastructure.commandline

import java.io.PrintStream

private const val USAGE: String = "Usage: java -jar myGame-ai.jar <command>"
private const val EXIT_USAGE: Int = 64

class CommandLine(private val console: PrintStream) {
    fun run(arguments: List<String>): Int {
        val command: String = arguments.firstOrNull() ?: return refuse(USAGE)
        return refuse("Unknown command: $command\n$USAGE")
    }

    private fun refuse(message: String): Int {
        console.println(message)
        return EXIT_USAGE
    }
}
