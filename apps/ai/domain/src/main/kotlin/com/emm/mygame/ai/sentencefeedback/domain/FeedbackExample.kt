package com.emm.mygame.ai.sentencefeedback.domain

import com.emm.mygame.ai.contentreview.domain.ExampleId

data class FeedbackExample(
    val id: ExampleId,
    val sentence: String,
    val references: List<String>,
    val label: FeedbackLabel,
) {
    init {
        require(sentence.isNotBlank()) { "An example's sentence is never blank" }
        require(references.isNotEmpty()) { "An example holds at least one reference" }
    }
}
