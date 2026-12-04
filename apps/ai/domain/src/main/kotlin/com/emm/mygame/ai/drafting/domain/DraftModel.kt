package com.emm.mygame.ai.drafting.domain

import com.emm.mygame.ai.run.domain.Outcome

interface DraftModel {
    fun draftsOn(request: DraftRequest): Outcome<ModelDrafts>
}
