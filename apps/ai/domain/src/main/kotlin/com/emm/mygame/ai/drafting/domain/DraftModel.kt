package com.emm.mygame.ai.drafting.domain

import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.Vendor

interface DraftModel {
    val vendor: Vendor

    fun draftsOn(request: DraftRequest): Outcome<ModelDrafts>
}
