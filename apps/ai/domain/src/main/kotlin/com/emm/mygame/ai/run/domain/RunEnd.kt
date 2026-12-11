package com.emm.mygame.ai.run.domain

sealed interface RunEnd {
    data object Complete : RunEnd

    data class Stopped(val failure: RunFailure) : RunEnd
}
