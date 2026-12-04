package com.emm.mygame.ai.sentencefeedback.domain

import com.emm.mygame.ai.contentreview.domain.ModelParameters
import com.emm.mygame.ai.run.domain.ModelId

data class FeedbackRequest(val model: ModelId, val prompt: String, val parameters: ModelParameters) {
    init {
        require(prompt.isNotBlank()) { "A prompt is never blank" }
    }
}
