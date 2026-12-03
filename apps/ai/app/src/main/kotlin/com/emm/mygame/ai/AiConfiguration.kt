package com.emm.mygame.ai

import com.emm.mygame.ai.contentreview.domain.VerdictModel
import com.emm.mygame.ai.contentreview.infrastructure.GroqVerdictModel
import com.emm.mygame.ai.platform.infrastructure.commandline.CommandLine
import com.emm.mygame.ai.run.domain.BytesPerToken
import com.emm.mygame.ai.run.domain.Limit
import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.Vendor
import com.emm.mygame.ai.run.domain.WindowLimits
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.client.JdkClientHttpRequestFactory
import org.springframework.web.client.RestClient
import tools.jackson.databind.json.JsonMapper
import java.net.URI
import java.net.http.HttpClient
import java.time.Duration
import java.time.LocalDate

private val groqBaseUrl: URI = URI("https://api.groq.com")
private val groqReadTimeout: Duration = Duration.ofSeconds(60)

@Configuration(proxyBeanMethods = false)
class AiConfiguration {
    @Bean
    fun commandLine(): CommandLine = CommandLine(System.err)

    @Bean
    fun limitTable(): LimitTable = LimitTable(
        models = mapOf(
            ModelId("openai/gpt-oss-120b") to ModelLimits(
                vendor = Vendor("Groq"),
                readOn = LocalDate.parse("2026-12-02"),
                perMinute = WindowLimits(requests = Limit.Of(count = 30), tokens = Limit.Of(count = 8_000)),
                perDay = WindowLimits(requests = Limit.Of(count = 1_000), tokens = Limit.Of(count = 200_000)),
                bytesPerToken = BytesPerToken.Unmeasured,
            ),
            ModelId("gemini-4-hydrogen") to ModelLimits(
                vendor = Vendor("Google"),
                readOn = LocalDate.parse("2026-12-03"),
                perMinute = WindowLimits(requests = Limit.Of(count = 5), tokens = Limit.Of(count = 250_000)),
                perDay = WindowLimits(requests = Limit.Of(count = 20), tokens = Limit.None),
                bytesPerToken = BytesPerToken.Unmeasured,
            ),
        ),
    )

    @Bean
    fun verdictModel(limitTable: LimitTable): VerdictModel = GroqVerdictModel(
        client = groqRestClient(groqBaseUrl, groqReadTimeout),
        json = JsonMapper.builder().build(),
        environment = System::getenv,
        limits = limitTable,
    )
}

internal fun groqRestClient(baseUrl: URI, readTimeout: Duration): RestClient = RestClient.builder()
    .baseUrl(baseUrl.toString())
    .requestFactory(
        JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(readTimeout).build())
            .apply { setReadTimeout(readTimeout) },
    )
    .build()
