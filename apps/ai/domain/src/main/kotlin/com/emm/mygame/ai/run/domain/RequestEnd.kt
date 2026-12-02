package com.emm.mygame.ai.run.domain

sealed interface RequestEnd {
    data class Billed(val cost: MicroDollars) : RequestEnd

    data object NoUsage : RequestEnd
}
