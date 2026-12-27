package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.call.application.RunScriptedCalls
import com.emm.mygame.ai.call.infrastructure.CallDatasetReader
import com.emm.mygame.ai.call.infrastructure.CallPromptReader
import com.emm.mygame.ai.contentreview.application.RunContentReview
import com.emm.mygame.ai.contentreview.domain.VerdictModel
import com.emm.mygame.ai.contentreview.infrastructure.DatasetReader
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
import com.emm.mygame.ai.drafting.infrastructure.GatedDraftReader
import com.emm.mygame.ai.drafting.infrastructure.JudgeRecording
import com.emm.mygame.ai.drafting.infrastructure.JudgedRowsReader
import com.emm.mygame.ai.platform.infrastructure.commandline.call.CallCommand
import com.emm.mygame.ai.platform.infrastructure.commandline.draft.DraftCommand
import com.emm.mygame.ai.platform.infrastructure.commandline.draft.DraftSources
import com.emm.mygame.ai.platform.infrastructure.commandline.feedback.FeedbackCommand
import com.emm.mygame.ai.platform.infrastructure.commandline.judge.JudgeCommand
import com.emm.mygame.ai.platform.infrastructure.commandline.judge.JudgeSources
import com.emm.mygame.ai.platform.infrastructure.commandline.review.ReviewCommand
import com.emm.mygame.ai.platform.infrastructure.commandline.serve.ServeCommand
import com.emm.mygame.ai.platform.infrastructure.commandline.serve.UntilProcessEnds
import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.Wait
import com.emm.mygame.ai.run.infrastructure.recordRoot
import com.emm.mygame.ai.run.infrastructure.runRetryPolicyOf
import com.emm.mygame.ai.sentencefeedback.application.AnswerSentence
import com.emm.mygame.ai.sentencefeedback.application.RunSentenceFeedback
import com.emm.mygame.ai.sentencefeedback.application.ServeSentenceFeedback
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackCandidate
import com.emm.mygame.ai.sentencefeedback.infrastructure.FeedbackDatasetReader
import com.emm.mygame.ai.sentencefeedback.infrastructure.FeedbackPromptReader
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import tools.jackson.databind.json.JsonMapper
import java.nio.file.Path
import java.time.InstantSource

@Configuration(proxyBeanMethods = false)
class CommandLineConfiguration {
    @Bean
    fun reviewCommand(
        reviewPromptReader: ReviewPromptReader,
        datasetReader: DatasetReader,
        runContentReview: RunContentReview,
    ): ReviewCommand = ReviewCommand(
        prompts = reviewPromptReader,
        datasets = datasetReader,
        review = runContentReview,
        retryPolicyOf = ::runRetryPolicyOf,
        output = System.out,
        errors = System.err,
    )

    @Bean
    fun draftSources(draftPromptReader: DraftPromptReader, briefReader: BriefReader): DraftSources =
        DraftSources(prompts = draftPromptReader, briefs = briefReader)

    @Bean
    fun draftCommand(
        json: JsonMapper,
        limitTable: LimitTable,
        clock: InstantSource,
        draftModel: DraftModel,
        wait: Wait,
        draftSources: DraftSources,
        draftRecording: DraftRecording,
    ): DraftCommand = DraftCommand(
        sources = draftSources,
        runs = recordRoot.toAbsolutePath(),
        draftingWith = { recordTo: Path, recorder: DraftRecorder ->
            DraftLaterFrames(limitTable, clock, draftModel, wait, recorder, DraftedBriefsReader(recordTo, json))
        },
        recording = draftRecording,
        retryPolicyOf = ::runRetryPolicyOf,
        output = System.out,
        errors = System.err,
    )

    @Bean
    fun judgeSources(reviewPromptReader: ReviewPromptReader, gatedDraftReader: GatedDraftReader): JudgeSources =
        JudgeSources(prompts = reviewPromptReader, gatedDrafts = gatedDraftReader)

    @Bean
    fun judgeCommand(
        json: JsonMapper,
        limitTable: LimitTable,
        clock: InstantSource,
        verdictModel: VerdictModel,
        wait: Wait,
        judgeSources: JudgeSources,
        judgeRecording: JudgeRecording,
    ): JudgeCommand = JudgeCommand(
        sources = judgeSources,
        judgingWith = { recordTo: Path, recorder: JudgeRecorder ->
            JudgeGatedDrafts(limitTable, clock, verdictModel, wait, recorder, JudgedRowsReader(recordTo, json))
        },
        recording = judgeRecording,
        retryPolicyOf = ::runRetryPolicyOf,
        output = System.out,
        errors = System.err,
    )

    @Bean
    fun feedbackCommand(
        feedbackPromptReader: FeedbackPromptReader,
        feedbackDatasetReader: FeedbackDatasetReader,
        runSentenceFeedback: RunSentenceFeedback,
    ): FeedbackCommand = FeedbackCommand(
        prompts = feedbackPromptReader,
        datasets = feedbackDatasetReader,
        feedback = runSentenceFeedback,
        retryPolicyOf = ::runRetryPolicyOf,
        output = System.out,
        errors = System.err,
    )

    @Bean
    fun callCommand(
        callPromptReader: CallPromptReader,
        callDatasetReader: CallDatasetReader,
        runScriptedCalls: RunScriptedCalls,
    ): CallCommand = CallCommand(
        prompts = callPromptReader,
        datasets = callDatasetReader,
        calls = runScriptedCalls,
        retryPolicyOf = ::runRetryPolicyOf,
        output = System.out,
        errors = System.err,
    )

    @Bean
    fun serveCommand(
        json: JsonMapper,
        limitTable: LimitTable,
        feedbackPromptReader: FeedbackPromptReader,
        servedAnswering: AnswerSentence,
    ): ServeCommand = ServeCommand(
        prompts = feedbackPromptReader,
        admitting = { candidate: FeedbackCandidate, cap: RequestsAndTokens ->
            ServeSentenceFeedback.admitted(candidate, cap, limitTable, servedAnswering)
        },
        json = json,
        environment = System::getenv,
        lifetime = UntilProcessEnds(),
        output = System.out,
        errors = System.err,
    )

    @Bean
    fun commandLine(
        reviewCommand: ReviewCommand,
        draftCommand: DraftCommand,
        judgeCommand: JudgeCommand,
        feedbackCommand: FeedbackCommand,
        callCommand: CallCommand,
        serveCommand: ServeCommand,
    ): CommandLine = CommandLine(
        errors = System.err,
        commands = mapOf(
            "run" to reviewCommand,
            "draft" to draftCommand,
            "judge" to judgeCommand,
            "feedback" to feedbackCommand,
            "call" to callCommand,
            "serve" to serveCommand,
        ),
    )
}
