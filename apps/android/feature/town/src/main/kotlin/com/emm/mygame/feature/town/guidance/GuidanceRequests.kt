package com.emm.mygame.feature.town.guidance

import com.emm.mygame.core.model.town.guidance.TipKind
import com.emm.mygame.core.model.town.guidance.TownGuidanceRepository
import com.emm.mygame.core.model.town.guidance.TownGuidanceResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal class GuidanceRequests(
    private val towns: TownGuidanceRepository,
    private val scope: CoroutineScope,
    private val onClosed: () -> Unit,
) {

    var closedTips: Set<TipKind> = emptySet()
        private set

    private var waiting: Set<TipKind> = emptySet()

    private var unsent: Set<TipKind> = emptySet()

    fun closeTip(tip: TipKind) {
        if (tip in closedTips) return
        closedTips = closedTips + tip
        onClosed()
        send(tip)
    }

    fun resendUnsent() {
        unsent.forEach(::send)
    }

    private fun send(tip: TipKind) {
        if (tip in waiting) return
        waiting = waiting + tip
        unsent = unsent - tip
        scope.launch {
            val answer: TownGuidanceResult = towns.markTipSeen(tip)
            waiting = waiting - tip
            if (answer == TownGuidanceResult.Unreachable) unsent = unsent + tip
        }
    }
}
