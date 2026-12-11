package com.emm.mygame.ai.contentreview.infrastructure

import com.emm.mygame.ai.contentreview.application.RunContentReview
import com.emm.mygame.ai.contentreview.domain.VerdictModel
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
class ContentReviewConfiguration {
    @Bean
    fun verdictModel(groqChat: GroqChat, json: JsonMapper): VerdictModel = GroqVerdictModel(groqChat, json)

    @Bean
    fun reviewPromptReader(promptReader: PromptReader): ReviewPromptReader = ReviewPromptReader(promptReader)

    @Bean
    fun datasetReader(json: JsonMapper): DatasetReader = DatasetReader(json)

    @Bean
    fun runContentReview(
        json: JsonMapper,
        limitTable: LimitTable,
        clock: InstantSource,
        verdictModel: VerdictModel,
        wait: Wait,
    ): RunContentReview = RunContentReview(
        limits = limitTable,
        clock = clock,
        model = verdictModel,
        wait = wait,
        recorder = JsonLinesReviewRecorder(
            JsonLinesRecord(recordRoot.toAbsolutePath(), json, runRecordFailures),
        ),
    )
}
