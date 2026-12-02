package com.emm.mygame.ai

import com.emm.mygame.ai.platform.infrastructure.commandline.CommandLine
import org.springframework.boot.Banner
import org.springframework.boot.SpringApplication
import kotlin.system.exitProcess

fun aiApplication(): SpringApplication {
    val application = SpringApplication(AiConfiguration::class.java)
    application.setBannerMode(Banner.Mode.OFF)
    application.setLogStartupInfo(false)
    return application
}

fun main(arguments: Array<String>) {
    val status: Int = aiApplication().run().use { context ->
        context.getBean(CommandLine::class.java).run(arguments.toList())
    }
    exitProcess(status)
}
