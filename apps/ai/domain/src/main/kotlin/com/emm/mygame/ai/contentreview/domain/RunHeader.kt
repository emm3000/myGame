package com.emm.mygame.ai.contentreview.domain

import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import java.time.LocalDate

data class RunHeader(
    val candidate: ModelId,
    val prompt: PromptId,
    val day: LocalDate,
    val datasetName: String,
    val datasetVersion: Int,
    val parameters: ModelParameters,
    val cap: RequestsAndTokens,
    val most: RequestsAndTokens,
)
