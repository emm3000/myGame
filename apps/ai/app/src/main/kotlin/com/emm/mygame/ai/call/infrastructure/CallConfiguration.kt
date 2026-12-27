package com.emm.mygame.ai.call.infrastructure

import com.emm.mygame.ai.call.application.RunScriptedCalls
import com.emm.mygame.ai.call.domain.CallModel
import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.Wait
import com.emm.mygame.ai.run.infrastructure.GroqChat
import com.emm.mygame.ai.run.infrastructure.JsonLinesRecord
import com.emm.mygame.ai.run.infrastructure.PromptReader
import com.emm.mygame.ai.run.infrastructure.recordRoot
import com.emm.mygame.ai.run.infrastructure.runRecordFailures
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import tools.jackson.databind.json.JsonMapper
import java.time.InstantSource

@Configuration(proxyBeanMethods = false)
class CallConfiguration {
    @Bean
    fun callModel(groqChat: GroqChat, json: JsonMapper): CallModel = GroqCallModel(groqChat, json)

    @Bean
    fun callPromptReader(promptReader: PromptReader): CallPromptReader = CallPromptReader(promptReader)

    @Bean
    fun callDatasetReader(json: JsonMapper): CallDatasetReader = CallDatasetReader(json)

    @Bean
    fun runScriptedCalls(
        json: JsonMapper,
        limitTable: LimitTable,
        clock: InstantSource,
        callModel: CallModel,
        wait: Wait,
    ): RunScriptedCalls = RunScriptedCalls(
        limits = limitTable,
        clock = clock,
        model = callModel,
        wait = wait,
        recorder = JsonLinesCallRecorder(JsonLinesRecord(recordRoot.toAbsolutePath(), json, runRecordFailures)),
    )
}
