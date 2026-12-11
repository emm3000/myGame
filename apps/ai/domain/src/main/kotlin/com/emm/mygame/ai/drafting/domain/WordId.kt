package com.emm.mygame.ai.drafting.domain

@JvmInline
value class WordId(val value: String) {
    init {
        require(value.isNotBlank()) { "A word id is never blank" }
    }

    override fun toString(): String = value
}
