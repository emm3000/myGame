package com.emm.mygame.ai.drafting.application

import com.emm.mygame.ai.contentreview.domain.ModelParameters
import com.emm.mygame.ai.contentreview.domain.Prompt
import com.emm.mygame.ai.drafting.domain.GatedDraft
import com.emm.mygame.ai.drafting.domain.JudgedBefore
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.SpendLedger
import java.time.Duration

data class JudgingRun(
    val judge: ModelId,
    val prompt: Prompt,
    val gatedDrafts: List<GatedDraft>,
    val judgedBefore: List<JudgedBefore>,
    val parameters: ModelParameters,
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
