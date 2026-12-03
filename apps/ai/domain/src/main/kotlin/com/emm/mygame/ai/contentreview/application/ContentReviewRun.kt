package com.emm.mygame.ai.contentreview.application

import com.emm.mygame.ai.contentreview.domain.Dataset
import com.emm.mygame.ai.contentreview.domain.ModelParameters
import com.emm.mygame.ai.contentreview.domain.Prompt
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.SpendLedger
import java.time.Duration

data class ContentReviewRun(
    val candidate: ModelId,
    val prompt: Prompt,
    val dataset: Dataset,
    val parameters: ModelParameters,
    val ledger: SpendLedger,
    val retryCount: Int,
    val defaultRetryWait: Duration,
    val longestRetryWait: Duration,
) {
    init {
        require(retryCount >= 0) { "A retry count is never negative: $retryCount" }
        require(!defaultRetryWait.isNegative) { "A retry's wait is never negative: $defaultRetryWait" }
        require(defaultRetryWait <= longestRetryWait) {
            "A run's default retry wait is within its longest: $defaultRetryWait over $longestRetryWait"
        }
    }
}
