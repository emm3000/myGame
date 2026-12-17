package com.emm.mygame.core.model.learning

import kotlinx.serialization.Serializable

@Serializable
@JvmInline
value class WordId(val value: String) {

    init {
        require(value.isNotBlank()) { "a word id is never blank" }
    }
}
