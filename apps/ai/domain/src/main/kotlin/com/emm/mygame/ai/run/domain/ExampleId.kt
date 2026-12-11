package com.emm.mygame.ai.run.domain

@JvmInline
value class ExampleId(val value: String) {
    init {
        require(value.isNotBlank()) { "An example id is never blank" }
    }
}
