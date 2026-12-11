package com.emm.mygame.ai.sentencefeedback.domain

import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.Vendor

interface FeedbackModel {
    val vendor: Vendor

    fun feedbackOn(request: FeedbackRequest, limits: ModelLimits): Outcome<ModelFeedback>
}
