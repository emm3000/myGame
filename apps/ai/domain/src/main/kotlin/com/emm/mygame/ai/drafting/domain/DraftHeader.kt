package com.emm.mygame.ai.drafting.domain

import com.emm.mygame.ai.contentreview.domain.PromptId
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import java.time.Instant

data class DraftHeader(
    val candidate: ModelId,
    val prompt: PromptId,
    val start: Instant,
    val parameters: DraftParameters,
    val candidateCap: RequestsAndTokens,
    val candidateMost: RequestsAndTokens,
    val skipped: List<BriefKey>,
)
