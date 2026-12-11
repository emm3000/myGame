package com.emm.mygame.ai.drafting.application

import com.emm.mygame.ai.drafting.domain.Brief
import com.emm.mygame.ai.drafting.domain.BriefKey
import com.emm.mygame.ai.drafting.domain.DraftParameters
import com.emm.mygame.ai.drafting.domain.DraftPrompt
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.RetryPolicy
import com.emm.mygame.ai.run.domain.SpendLedger

data class DraftingRun(
    val candidate: ModelId,
    val prompt: DraftPrompt,
    val briefs: List<Brief>,
    val drafted: Set<BriefKey>,
    val parameters: DraftParameters,
    val ledger: SpendLedger,
    val retries: RetryPolicy,
)
