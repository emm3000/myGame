package com.emm.mygame.ai.drafting.application

import com.emm.mygame.ai.contentreview.domain.Prompt
import com.emm.mygame.ai.drafting.domain.GatedDraft
import com.emm.mygame.ai.drafting.domain.JudgedBefore
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelParameters
import com.emm.mygame.ai.run.domain.RetryPolicy
import com.emm.mygame.ai.run.domain.SpendLedger

data class JudgingRun(
    val judge: ModelId,
    val prompt: Prompt,
    val gatedDrafts: List<GatedDraft>,
    val judgedBefore: List<JudgedBefore>,
    val parameters: ModelParameters,
    val ledger: SpendLedger,
    val retries: RetryPolicy,
)
