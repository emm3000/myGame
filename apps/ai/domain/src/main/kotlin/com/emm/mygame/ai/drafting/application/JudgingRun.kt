package com.emm.mygame.ai.drafting.application

import com.emm.mygame.ai.contentreview.domain.ReviewPrompt
import com.emm.mygame.ai.drafting.domain.GatedDraft
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelParameters
import com.emm.mygame.ai.run.domain.RetryPolicy
import com.emm.mygame.ai.run.domain.SpendLedger

data class JudgingRun(
    val judge: ModelId,
    val prompt: ReviewPrompt,
    val gatedDrafts: List<GatedDraft>,
    val parameters: ModelParameters,
    val ledger: SpendLedger,
    val retries: RetryPolicy,
)
