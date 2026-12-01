package com.emm.mygame.feature.town.guidance

import com.emm.mygame.core.model.town.guidance.TipKind

internal data class ClosedGuidance(val tips: Set<TipKind>, val isGoalClosed: Boolean) {

    companion object {
        val none: ClosedGuidance = ClosedGuidance(tips = emptySet(), isGoalClosed = false)
    }
}
