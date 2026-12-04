package com.emm.mygame.ai.drafting.application

import com.emm.mygame.ai.drafting.domain.Brief
import com.emm.mygame.ai.drafting.domain.BriefKey
import com.emm.mygame.ai.drafting.domain.DraftParameters
import com.emm.mygame.ai.drafting.domain.DraftPrompt
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.SpendLedger
import java.time.Duration

data class DraftingRun(
    val candidate: ModelId,
    val prompt: DraftPrompt,
    val briefs: List<Brief>,
    val drafted: Set<BriefKey>,
    val parameters: DraftParameters,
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
