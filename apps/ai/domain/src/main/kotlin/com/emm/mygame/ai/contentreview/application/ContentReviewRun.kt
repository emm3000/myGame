package com.emm.mygame.ai.contentreview.application

import com.emm.mygame.ai.contentreview.domain.Dataset
import com.emm.mygame.ai.contentreview.domain.Prompt
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelParameters
import com.emm.mygame.ai.run.domain.RetryPolicy
import com.emm.mygame.ai.run.domain.SpendLedger

data class ContentReviewRun(
    val candidate: ModelId,
    val prompt: Prompt,
    val dataset: Dataset,
    val parameters: ModelParameters,
    val ledger: SpendLedger,
    val retries: RetryPolicy,
)
