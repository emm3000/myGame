package com.emm.mygame.ai.drafting.domain

@JvmInline
value class LessonId(val value: String) {
    init {
        require(value.isNotBlank()) { "A lesson id is never blank" }
    }

    override fun toString(): String = value
}
