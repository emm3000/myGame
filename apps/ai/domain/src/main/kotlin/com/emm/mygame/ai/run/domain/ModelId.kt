package com.emm.mygame.ai.run.domain

@JvmInline
value class ModelId(val value: String) {
    init {
        require(value.isNotBlank()) { "A model id is never blank" }
    }
}
