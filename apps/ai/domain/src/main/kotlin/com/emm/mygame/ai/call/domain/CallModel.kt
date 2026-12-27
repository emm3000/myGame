package com.emm.mygame.ai.call.domain

import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.Vendor

interface CallModel {
    val vendor: Vendor

    fun lineOn(request: CallRequest, limits: ModelLimits): Outcome<ModelLine>
}
