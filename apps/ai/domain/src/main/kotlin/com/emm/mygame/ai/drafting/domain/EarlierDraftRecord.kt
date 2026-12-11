package com.emm.mygame.ai.drafting.domain

import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.PromptId

data class EarlierDraftRecord(val prompt: PromptId, val candidate: ModelId, val drafted: Set<BriefKey>) {
    fun draftedFor(runPrompt: PromptId, runCandidate: ModelId): Set<BriefKey> =
        if (prompt == runPrompt && candidate == runCandidate) drafted else emptySet()
}
