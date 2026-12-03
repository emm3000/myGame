package com.emm.mygame.ai.contentreview.domain

import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.RequestEnd

data class ModelVerdict(
    val verdict: Verdict,
    val servedModel: ModelId,
    val fingerprint: String?,
    val usage: RequestEnd,
)
