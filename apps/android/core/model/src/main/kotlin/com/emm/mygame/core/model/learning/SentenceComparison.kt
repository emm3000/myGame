package com.emm.mygame.core.model.learning

data class SentenceComparison(
    val word: String,
    val frame: List<FrameSpan>,
    val typed: List<TypedSpan>,
) {

    data class FrameSpan(val text: String, val isMissed: Boolean)

    data class TypedSpan(val text: String, val isExtra: Boolean)
}
