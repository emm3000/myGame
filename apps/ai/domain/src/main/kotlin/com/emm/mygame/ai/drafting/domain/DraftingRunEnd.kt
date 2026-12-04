package com.emm.mygame.ai.drafting.domain

import com.emm.mygame.ai.run.domain.RunFailure

sealed interface DraftingRunEnd {
    data object Complete : DraftingRunEnd

    data class Stopped(val failure: RunFailure) : DraftingRunEnd
}
