package com.emm.mygame.ai.sentencefeedback.infrastructure

import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.Wait
import com.emm.mygame.ai.run.infrastructure.GroqChat
import com.emm.mygame.ai.run.infrastructure.JsonLinesRecord
import com.emm.mygame.ai.run.infrastructure.PromptReader
import com.emm.mygame.ai.run.infrastructure.groqBaseUrl
import com.emm.mygame.ai.run.infrastructure.recordRoot
import com.emm.mygame.ai.run.infrastructure.runRecordFailures
import com.emm.mygame.ai.run.infrastructure.vendorRestClient
import com.emm.mygame.ai.sentencefeedback.application.AnswerSentence
import com.emm.mygame.ai.sentencefeedback.application.RunSentenceFeedback
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackModel
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import tools.jackson.databind.json.JsonMapper
import java.time.Duration
import java.time.InstantSource

private val servedGroqConnectAndReadWait: Duration = Duration.ofSeconds(5)

@Configuration(proxyBeanMethods = false)
class SentenceFeedbackConfiguration {
    @Bean
    fun feedbackModel(groqChat: GroqChat, json: JsonMapper): FeedbackModel = GroqFeedbackModel(groqChat, json)

    @Bean
    fun feedbackPromptReader(promptReader: PromptReader): FeedbackPromptReader = FeedbackPromptReader(promptReader)

    @Bean
    fun feedbackDatasetReader(json: JsonMapper): FeedbackDatasetReader = FeedbackDatasetReader(json)

    @Bean
    fun runSentenceFeedback(
        json: JsonMapper,
        limitTable: LimitTable,
        clock: InstantSource,
        feedbackModel: FeedbackModel,
        wait: Wait,
    ): RunSentenceFeedback = RunSentenceFeedback(
        limits = limitTable,
        clock = clock,
        answering = AnswerSentence(feedbackModel),
        wait = wait,
        recorder = JsonLinesFeedbackRecorder(
            JsonLinesRecord(recordRoot.toAbsolutePath(), json, runRecordFailures),
        ),
    )

    @Bean
    fun servedAnswering(json: JsonMapper): AnswerSentence {
        val chat = GroqChat(
            client = vendorRestClient(groqBaseUrl, servedGroqConnectAndReadWait),
            json = json,
            environment = System::getenv,
        )
        return AnswerSentence(GroqFeedbackModel(chat, json))
    }
}
