package com.emm.mygame.ai

import com.emm.mygame.ai.contentreview.application.RunContentReview
import com.emm.mygame.ai.contentreview.domain.VerdictModel
import com.emm.mygame.ai.contentreview.infrastructure.DatasetReader
import com.emm.mygame.ai.contentreview.infrastructure.GroqVerdictModel
import com.emm.mygame.ai.contentreview.infrastructure.JsonLinesRunRecorder
import com.emm.mygame.ai.contentreview.infrastructure.ReviewPromptReader
import com.emm.mygame.ai.drafting.application.DraftLaterFrames
import com.emm.mygame.ai.drafting.application.JudgeGatedDrafts
import com.emm.mygame.ai.drafting.domain.DraftModel
import com.emm.mygame.ai.drafting.domain.DraftRecorder
import com.emm.mygame.ai.drafting.domain.JudgeRecorder
import com.emm.mygame.ai.drafting.infrastructure.BriefReader
import com.emm.mygame.ai.drafting.infrastructure.DraftPromptReader
import com.emm.mygame.ai.drafting.infrastructure.DraftRecording
import com.emm.mygame.ai.drafting.infrastructure.DraftedBriefsReader
import com.emm.mygame.ai.drafting.infrastructure.DraftsFile
import com.emm.mygame.ai.drafting.infrastructure.GatedDraftReader
import com.emm.mygame.ai.drafting.infrastructure.GeminiDraftModel
import com.emm.mygame.ai.drafting.infrastructure.JudgeRecording
import com.emm.mygame.ai.drafting.infrastructure.JudgedRowsReader
import com.emm.mygame.ai.platform.infrastructure.commandline.CommandLine
import com.emm.mygame.ai.platform.infrastructure.commandline.DraftCommand
import com.emm.mygame.ai.platform.infrastructure.commandline.DraftSources
import com.emm.mygame.ai.platform.infrastructure.commandline.FeedbackCommand
import com.emm.mygame.ai.platform.infrastructure.commandline.JudgeCommand
import com.emm.mygame.ai.platform.infrastructure.commandline.JudgeSources
import com.emm.mygame.ai.platform.infrastructure.commandline.RunCommand
import com.emm.mygame.ai.platform.infrastructure.commandline.RunWaits
import com.emm.mygame.ai.platform.infrastructure.commandline.ServeCommand
import com.emm.mygame.ai.platform.infrastructure.commandline.UntilProcessEnds
import com.emm.mygame.ai.platform.infrastructure.commandline.recordRoot
import com.emm.mygame.ai.run.domain.BytesPerToken
import com.emm.mygame.ai.run.domain.Limit
import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.Vendor
import com.emm.mygame.ai.run.domain.Wait
import com.emm.mygame.ai.run.domain.WindowLimits
import com.emm.mygame.ai.run.infrastructure.GroqChat
import com.emm.mygame.ai.run.infrastructure.JsonLinesRecord
import com.emm.mygame.ai.run.infrastructure.PromptReader
import com.emm.mygame.ai.run.infrastructure.SleepingWait
import com.emm.mygame.ai.sentencefeedback.application.AnswerSentence
import com.emm.mygame.ai.sentencefeedback.application.RunSentenceFeedback
import com.emm.mygame.ai.sentencefeedback.application.ServeSentenceFeedback
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackCandidate
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackModel
import com.emm.mygame.ai.sentencefeedback.infrastructure.FeedbackDatasetReader
import com.emm.mygame.ai.sentencefeedback.infrastructure.FeedbackPromptReader
import com.emm.mygame.ai.sentencefeedback.infrastructure.GroqFeedbackModel
import com.emm.mygame.ai.sentencefeedback.infrastructure.JsonLinesFeedbackRecorder
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.client.RestClient
import tools.jackson.databind.json.JsonMapper
import java.net.URI
import java.time.Duration
import java.time.InstantSource

private val groqBaseUrl: URI = URI("https://api.groq.com")
private val groqReadTimeout: Duration = Duration.ofSeconds(60)
private val servedGroqConnectAndReadWait: Duration = Duration.ofSeconds(5)
private val geminiBaseUrl: URI = URI("https://generativelanguage.googleapis.com")
private val geminiReadTimeout: Duration = Duration.ofSeconds(120)
private val runLongestWait: Duration = Duration.ofSeconds(60)
private val runDefaultRateLimitWait: Duration = Duration.ofSeconds(10)

@Configuration(proxyBeanMethods = false)
class AiConfiguration {
    @Bean
    fun clock(): InstantSource = InstantSource.system()

    @Bean
    fun json(): JsonMapper = JsonMapper.builder().build()

    @Bean
    fun wait(clock: InstantSource): Wait = SleepingWait(clock)

    @Bean
    fun runCommand(
        json: JsonMapper,
        limitTable: LimitTable,
        clock: InstantSource,
        verdictModel: VerdictModel,
        wait: Wait,
    ): RunCommand = RunCommand(
        prompts = ReviewPromptReader(PromptReader(AiConfiguration::class.java.classLoader)),
        datasets = DatasetReader(json),
        review = RunContentReview(
            limits = limitTable,
            clock = clock,
            model = verdictModel,
            wait = wait,
            recorder = JsonLinesRunRecorder(JsonLinesRecord(recordRoot.toAbsolutePath(), json)),
        ),
        waits = RunWaits(defaultRateLimitWait = runDefaultRateLimitWait, longestWait = runLongestWait),
        output = System.out,
        errors = System.err,
    )

    @Bean
    fun draftCommand(
        json: JsonMapper,
        limitTable: LimitTable,
        clock: InstantSource,
        draftModel: DraftModel,
        wait: Wait,
    ): DraftCommand = DraftCommand(
        sources = DraftSources(
            prompts = DraftPromptReader(PromptReader(AiConfiguration::class.java.classLoader)),
            briefs = BriefReader(json),
            drafted = DraftedBriefsReader(json),
        ),
        runs = recordRoot.toAbsolutePath(),
        draftingWith = { recorder: DraftRecorder -> DraftLaterFrames(limitTable, clock, draftModel, wait, recorder) },
        recording = DraftRecording(json, DraftsFile(json)),
        waits = RunWaits(defaultRateLimitWait = runDefaultRateLimitWait, longestWait = runLongestWait),
        output = System.out,
        errors = System.err,
    )

    @Bean
    fun judgeCommand(
        json: JsonMapper,
        limitTable: LimitTable,
        clock: InstantSource,
        verdictModel: VerdictModel,
        wait: Wait,
    ): JudgeCommand = JudgeCommand(
        sources = JudgeSources(
            prompts = ReviewPromptReader(PromptReader(AiConfiguration::class.java.classLoader)),
            gatedDrafts = GatedDraftReader(json),
            judged = JudgedRowsReader(json),
        ),
        judgingWith = { recorder: JudgeRecorder -> JudgeGatedDrafts(limitTable, clock, verdictModel, wait, recorder) },
        recording = JudgeRecording(json, DraftsFile(json)),
        waits = RunWaits(defaultRateLimitWait = runDefaultRateLimitWait, longestWait = runLongestWait),
        output = System.out,
        errors = System.err,
    )

    @Bean
    fun feedbackCommand(
        json: JsonMapper,
        limitTable: LimitTable,
        clock: InstantSource,
        feedbackModel: FeedbackModel,
        wait: Wait,
    ): FeedbackCommand = FeedbackCommand(
        prompts = FeedbackPromptReader(PromptReader(AiConfiguration::class.java.classLoader)),
        datasets = FeedbackDatasetReader(json),
        feedback = RunSentenceFeedback(
            limits = limitTable,
            clock = clock,
            answering = AnswerSentence(feedbackModel),
            wait = wait,
            recorder = JsonLinesFeedbackRecorder(JsonLinesRecord(recordRoot.toAbsolutePath(), json)),
        ),
        waits = RunWaits(defaultRateLimitWait = runDefaultRateLimitWait, longestWait = runLongestWait),
        output = System.out,
        errors = System.err,
    )

    @Bean
    fun serveCommand(json: JsonMapper, limitTable: LimitTable): ServeCommand = ServeCommand(
        prompts = FeedbackPromptReader(PromptReader(AiConfiguration::class.java.classLoader)),
        admitting = { candidate: FeedbackCandidate, cap: RequestsAndTokens ->
            ServeSentenceFeedback.admitted(candidate, cap, limitTable, servedAnswering(json, limitTable))
        },
        json = json,
        environment = System::getenv,
        lifetime = UntilProcessEnds(),
        output = System.out,
        errors = System.err,
    )

    @Bean
    fun commandLine(
        runCommand: RunCommand,
        draftCommand: DraftCommand,
        judgeCommand: JudgeCommand,
        feedbackCommand: FeedbackCommand,
        serveCommand: ServeCommand,
    ): CommandLine = CommandLine(
        errors = System.err,
        commands = mapOf(
            "run" to runCommand,
            "draft" to draftCommand,
            "judge" to judgeCommand,
            "feedback" to feedbackCommand,
            "serve" to serveCommand,
        ),
    )

    @Bean
    fun limitTable(): LimitTable = LimitTable(
        models = mapOf(
            ModelId("openai/gpt-oss-120b") to ModelLimits(
                vendor = Vendor("Groq"),
                perMinute = WindowLimits(requests = Limit.Of(count = 30), tokens = Limit.Of(count = 8_000)),
                perDay = WindowLimits(requests = Limit.Of(count = 1_000), tokens = Limit.Of(count = 200_000)),
                bytesPerToken = BytesPerToken.Measured(bytes = 2),
            ),
            ModelId("gemini-4-hydrogen") to ModelLimits(
                vendor = Vendor("Google"),
                perMinute = WindowLimits(requests = Limit.Of(count = 5), tokens = Limit.Of(count = 250_000)),
                perDay = WindowLimits(requests = Limit.Of(count = 20), tokens = Limit.None),
                bytesPerToken = BytesPerToken.Unmeasured,
            ),
        ),
    )

    @Bean
    fun groqChat(json: JsonMapper, limitTable: LimitTable): GroqChat = GroqChat(
        client = vendorRestClient(groqBaseUrl, groqReadTimeout),
        json = json,
        environment = System::getenv,
        limits = limitTable,
    )

    @Bean
    fun verdictModel(groqChat: GroqChat, json: JsonMapper): VerdictModel = GroqVerdictModel(groqChat, json)

    @Bean
    fun feedbackModel(groqChat: GroqChat, json: JsonMapper): FeedbackModel = GroqFeedbackModel(groqChat, json)

    private fun servedAnswering(json: JsonMapper, limitTable: LimitTable): AnswerSentence {
        val client: RestClient = vendorRestClient(groqBaseUrl, servedGroqConnectAndReadWait)
        val chat = GroqChat(client = client, json = json, environment = System::getenv, limits = limitTable)
        return AnswerSentence(GroqFeedbackModel(chat, json))
    }

    @Bean
    fun draftModel(json: JsonMapper): DraftModel = GeminiDraftModel(
        client = vendorRestClient(geminiBaseUrl, geminiReadTimeout),
        json = json,
        environment = System::getenv,
    )
}
