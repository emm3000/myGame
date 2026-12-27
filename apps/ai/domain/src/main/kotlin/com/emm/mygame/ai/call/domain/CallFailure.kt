package com.emm.mygame.ai.call.domain

import com.emm.mygame.ai.run.domain.RunFailure

sealed interface CallFailure : RunFailure.FeatureFailure {
    data object TurnNotLast : CallFailure
}
