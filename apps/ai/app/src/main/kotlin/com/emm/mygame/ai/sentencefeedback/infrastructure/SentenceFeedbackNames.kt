package com.emm.mygame.ai.sentencefeedback.infrastructure

import com.emm.mygame.ai.sentencefeedback.domain.FeedbackLabel
import com.emm.mygame.ai.sentencefeedback.domain.SentenceFeedback

internal const val NATURAL_NAME: String = "natural"
internal const val CORRECTED_NAME: String = "corrected"
internal const val UNCLEAR_NAME: String = "unclear"

internal val feedbackKindNames: List<String> = listOf(NATURAL_NAME, CORRECTED_NAME, UNCLEAR_NAME)

internal val feedbackLabelsByName: Map<String, FeedbackLabel> =
    mapOf(NATURAL_NAME to FeedbackLabel.Natural, CORRECTED_NAME to FeedbackLabel.Corrected)

internal fun kindNameOf(feedback: SentenceFeedback): String = when (feedback) {
    SentenceFeedback.Natural -> NATURAL_NAME
    is SentenceFeedback.Corrected -> CORRECTED_NAME
    SentenceFeedback.Unclear -> UNCLEAR_NAME
}
