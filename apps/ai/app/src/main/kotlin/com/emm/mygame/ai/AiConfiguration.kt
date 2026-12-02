package com.emm.mygame.ai

import com.emm.mygame.ai.platform.infrastructure.commandline.CommandLine
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration(proxyBeanMethods = false)
class AiConfiguration {
    @Bean
    fun commandLine(): CommandLine = CommandLine(System.err)
}
