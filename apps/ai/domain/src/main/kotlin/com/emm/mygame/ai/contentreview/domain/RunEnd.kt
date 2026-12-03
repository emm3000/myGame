package com.emm.mygame.ai.contentreview.domain

import com.emm.mygame.ai.run.domain.RunFailure

sealed interface RunEnd {
    data object Complete : RunEnd

    data class Stopped(val failure: RunFailure) : RunEnd
}
