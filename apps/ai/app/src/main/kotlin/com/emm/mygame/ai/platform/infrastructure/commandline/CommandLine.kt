package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.platform.infrastructure.commandline.call.CallArguments
import com.emm.mygame.ai.platform.infrastructure.commandline.draft.DraftArguments
import com.emm.mygame.ai.platform.infrastructure.commandline.feedback.FeedbackArguments
import com.emm.mygame.ai.platform.infrastructure.commandline.judge.JudgeArguments
import com.emm.mygame.ai.platform.infrastructure.commandline.review.ReviewArguments
import com.emm.mygame.ai.platform.infrastructure.commandline.serve.ServeArguments
import java.io.PrintStream

private val usage: String = listOf(
    "Usage: java -jar myGame-ai.jar <command> <flags>",
    "  run ${ReviewArguments.usage}",
    "  draft ${DraftArguments.usage}",
    "  judge ${JudgeArguments.usage}",
    "  feedback ${FeedbackArguments.usage}",
    "  call ${CallArguments.usage}",
    "  serve ${ServeArguments.usage}",
).joinToString("\n")

class CommandLine(private val errors: PrintStream, private val commands: Map<String, Command>) {
    fun run(arguments: List<String>): Int {
        val name: String = arguments.firstOrNull() ?: return refuse(usage)
        val command: Command = commands[name] ?: return refuse("Unknown command: $name\n$usage")
        return command.run(arguments.drop(1))
    }

    private fun refuse(message: String): Int {
        errors.println(message)
        return EXIT_USAGE
    }
}
