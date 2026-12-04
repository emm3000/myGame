package com.emm.mygame.ai.contentreview.domain

import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.Vendor

interface VerdictModel {
    val vendor: Vendor

    fun verdictOn(request: VerdictRequest): Outcome<ModelVerdict>
}
