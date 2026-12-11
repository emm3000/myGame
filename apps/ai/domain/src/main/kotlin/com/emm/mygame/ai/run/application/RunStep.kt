package com.emm.mygame.ai.run.application

import com.emm.mygame.ai.run.domain.RunFailure

internal sealed interface RunStep {
    data object Continue : RunStep

    data class Stop(val failure: RunFailure) : RunStep
}
