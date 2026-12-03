package com.emm.mygame.ai.contentreview.domain

data class Dataset(val name: String, val version: Int, val examples: List<Example>) {
    init {
        require(examples.isNotEmpty()) { "A dataset holds at least one example" }
        require(examples.distinctBy(Example::id).size == examples.size) { "No two examples of a dataset share an id" }
    }
}
