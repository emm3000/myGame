package com.emm.mygame.ai.contentreview.domain

@JvmInline
value class ExampleId(val value: String) {
    init {
        require(value.isNotBlank()) { "An example id is never blank" }
    }
}
