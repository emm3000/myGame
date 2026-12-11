package com.emm.mygame.ai.sentencefeedback.application

import com.emm.mygame.ai.run.domain.GROQ
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.Vendor
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackModel
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackRequest
import com.emm.mygame.ai.sentencefeedback.domain.ModelFeedback

class ScriptedFeedbackModel(answers: List<Outcome<ModelFeedback>>, private val onRequest: () -> Unit = {}) :
    FeedbackModel {
    private val remaining: ArrayDeque<Outcome<ModelFeedback>> = ArrayDeque(answers)
    private val _prompts: MutableList<String> = mutableListOf()
    val prompts: List<String> get() = _prompts

    override val vendor: Vendor = GROQ

    override fun feedbackOn(request: FeedbackRequest, limits: ModelLimits): Outcome<ModelFeedback> {
        _prompts += request.prompt
        onRequest()
        return remaining.removeFirst()
    }
}
