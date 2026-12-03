package com.emm.mygame.ai.contentreview.domain

import com.emm.mygame.ai.run.domain.Outcome

interface VerdictModel {
    fun verdictOn(request: VerdictRequest): Outcome<ModelVerdict>
}
