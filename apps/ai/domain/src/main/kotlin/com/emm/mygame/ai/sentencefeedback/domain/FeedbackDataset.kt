package com.emm.mygame.ai.sentencefeedback.domain

import com.emm.mygame.ai.contentreview.domain.DatasetId

data class FeedbackDataset(val id: DatasetId, val examples: List<FeedbackExample>) {
    init {
        require(examples.isNotEmpty()) { "A dataset holds at least one example" }
        require(examples.distinctBy(FeedbackExample::id).size == examples.size) {
            "No two examples of a dataset share an id"
        }
    }
}
