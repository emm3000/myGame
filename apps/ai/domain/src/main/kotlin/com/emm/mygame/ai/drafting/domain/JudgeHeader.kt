package com.emm.mygame.ai.drafting.domain

import com.emm.mygame.ai.contentreview.domain.ModelParameters
import com.emm.mygame.ai.contentreview.domain.PromptId
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import java.time.Instant

data class JudgeHeader(
    val judge: ModelId,
    val prompt: PromptId,
    val start: Instant,
    val parameters: ModelParameters,
    val judgeCap: RequestsAndTokens,
    val judgeMost: RequestsAndTokens,
    val skipped: List<JudgedBefore>,
)
