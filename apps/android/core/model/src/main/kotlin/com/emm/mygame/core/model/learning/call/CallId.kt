package com.emm.mygame.core.model.learning.call

@JvmInline
value class CallId(val value: String) {

    init {
        require(value.isNotBlank()) { "a call id is never blank" }
    }
}
