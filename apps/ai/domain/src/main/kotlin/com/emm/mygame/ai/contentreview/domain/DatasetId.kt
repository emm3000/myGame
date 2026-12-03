package com.emm.mygame.ai.contentreview.domain

data class DatasetId(val name: String, val version: Int) {
    init {
        require(name.isNotBlank()) { "A dataset's name is never blank" }
        require(version >= 1) { "A dataset's version is at least one: $version" }
    }
}
