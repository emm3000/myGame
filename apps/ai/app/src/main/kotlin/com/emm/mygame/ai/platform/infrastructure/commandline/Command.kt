package com.emm.mygame.ai.platform.infrastructure.commandline

interface Command {
    fun run(arguments: List<String>): Int
}
