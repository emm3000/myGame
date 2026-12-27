package com.emm.mygame.ai.call.domain

import com.emm.mygame.ai.run.domain.DatasetId

data class CallDataset(val id: DatasetId, val examples: List<CallExample>) {
    init {
        require(examples.isNotEmpty()) { "A dataset holds at least one example" }
        require(examples.distinctBy(CallExample::id).size == examples.size) {
            "No two examples of a dataset share an id"
        }
    }
}
