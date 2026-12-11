package com.emm.mygame.ai.sentencefeedback.infrastructure

import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.ModelParameters
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.domain.ReasoningEffort
import com.emm.mygame.ai.run.domain.TokenUsage
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.Vendor
import com.emm.mygame.ai.run.infrastructure.GPT_OSS_120B
import com.emm.mygame.ai.run.infrastructure.groqLimitTable
import com.emm.mygame.ai.sentencefeedback.application.AnswerSentence
import com.emm.mygame.ai.sentencefeedback.application.ServeSentenceFeedback
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackCandidate
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackModel
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackPrompt
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackRequest
import com.emm.mygame.ai.sentencefeedback.domain.ModelFeedback
import com.emm.mygame.ai.sentencefeedback.domain.SentenceFeedback
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.LinkedBlockingDeque

const val SERVICE_TOKEN: String = "0123456789abcdef0123456789abcdef"

class ScriptedFeedbackModel(answers: List<Outcome<ModelFeedback>>) : FeedbackModel {
    private val remaining: LinkedBlockingDeque<Outcome<ModelFeedback>> = LinkedBlockingDeque(answers)
    private val _prompts: MutableList<String> = CopyOnWriteArrayList()
    val prompts: List<String> get() = _prompts.toList()

    override val vendor: Vendor = Vendor("Groq")

    override fun feedbackOn(request: FeedbackRequest, limits: ModelLimits): Outcome<ModelFeedback> {
        _prompts += request.prompt
        return remaining.removeFirst()
    }
}

fun answeredWith(feedback: SentenceFeedback): Outcome<ModelFeedback> = Outcome.Success(
    ModelFeedback(
        feedback = feedback,
        servedModel = GPT_OSS_120B,
        usage = TokenUsage.WithUsage(tokens = 300),
        promptTokens = 250,
        cachedTokens = 128,
        completionTokens = 50,
    ),
)

fun servedCandidate(): FeedbackCandidate = FeedbackCandidate(
    model = GPT_OSS_120B,
    prompt = (FeedbackPrompt.of(PromptId("sentence-feedback-1"), "Check:\n{{sentence}}") as Outcome.Success).value,
    parameters = ModelParameters(
        maxCompletionTokens = 512,
        reasoningEffort = ReasoningEffort.Low,
        seed = 7,
        temperature = 0.0,
        topP = 1.0,
    ),
)

fun servedWith(model: FeedbackModel, cap: RequestsAndTokens): ServeSentenceFeedback {
    val admission: Outcome<ServeSentenceFeedback> =
        ServeSentenceFeedback.admitted(servedCandidate(), cap, groqLimitTable(), AnswerSentence(model))
    return (admission as Outcome.Success).value
}
