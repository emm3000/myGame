package com.emm.mygame.ai.sentencefeedback.application

import com.emm.mygame.ai.run.domain.SpendLedger
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackCandidate
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackDataset
import java.time.Duration

data class SentenceFeedbackRun(
    val candidate: FeedbackCandidate,
    val dataset: FeedbackDataset,
    val ledger: SpendLedger,
    val retryCount: Int,
    val defaultRetryWait: Duration,
    val longestRetryWait: Duration,
) {
    init {
        require(!defaultRetryWait.isNegative) { "A retry's wait is never negative: $defaultRetryWait" }
        require(defaultRetryWait <= longestRetryWait) {
            "A run's default retry wait is within its longest: $defaultRetryWait over $longestRetryWait"
        }
    }
}
