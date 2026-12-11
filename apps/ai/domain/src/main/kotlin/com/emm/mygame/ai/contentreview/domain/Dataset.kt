package com.emm.mygame.ai.contentreview.domain

import com.emm.mygame.ai.run.domain.DatasetId

data class Dataset(val id: DatasetId, val examples: List<Example>) {
    init {
        require(examples.isNotEmpty()) { "A dataset holds at least one example" }
        require(examples.distinctBy(Example::id).size == examples.size) { "No two examples of a dataset share an id" }
    }
}
