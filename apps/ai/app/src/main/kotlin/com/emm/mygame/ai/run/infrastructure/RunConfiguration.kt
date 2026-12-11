package com.emm.mygame.ai.run.infrastructure

import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.Wait
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import tools.jackson.databind.json.JsonMapper
import java.time.Duration
import java.time.InstantSource

private val groqConnectAndReadTimeout: Duration = Duration.ofSeconds(60)

@Configuration(proxyBeanMethods = false)
class RunConfiguration {
    @Bean
    fun clock(): InstantSource = InstantSource.system()

    @Bean
    fun json(): JsonMapper = JsonMapper.builder().build()

    @Bean
    fun wait(clock: InstantSource): Wait = SleepingWait(clock)

    @Bean
    fun limitTable(): LimitTable = productionLimitTable

    @Bean
    fun promptReader(): PromptReader = PromptReader(RunConfiguration::class.java.classLoader)

    @Bean
    fun groqChat(json: JsonMapper): GroqChat = GroqChat(
        client = vendorRestClient(groqBaseUrl, groqConnectAndReadTimeout),
        json = json,
        environment = System::getenv,
    )
}
