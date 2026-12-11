package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.drafting.domain.DraftModel
import com.emm.mygame.ai.run.infrastructure.PromptReader
import com.emm.mygame.ai.run.infrastructure.vendorRestClient
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import tools.jackson.databind.json.JsonMapper
import java.net.URI
import java.time.Duration

private val geminiBaseUrl: URI = URI("https://generativelanguage.googleapis.com")
private val geminiConnectAndReadTimeout: Duration = Duration.ofSeconds(120)

@Configuration(proxyBeanMethods = false)
class DraftingConfiguration {
    @Bean
    fun draftModel(json: JsonMapper): DraftModel = GeminiDraftModel(
        client = vendorRestClient(geminiBaseUrl, geminiConnectAndReadTimeout),
        json = json,
        environment = System::getenv,
    )

    @Bean
    fun draftPromptReader(promptReader: PromptReader): DraftPromptReader = DraftPromptReader(promptReader)

    @Bean
    fun briefReader(json: JsonMapper): BriefReader = BriefReader(json)

    @Bean
    fun gatedDraftReader(json: JsonMapper): GatedDraftReader = GatedDraftReader(json)

    @Bean
    fun draftsFile(json: JsonMapper): DraftsFile = DraftsFile(json)

    @Bean
    fun draftRecording(json: JsonMapper, draftsFile: DraftsFile): DraftRecording = DraftRecording(json, draftsFile)

    @Bean
    fun judgeRecording(json: JsonMapper, draftsFile: DraftsFile): JudgeRecording = JudgeRecording(json, draftsFile)
}
