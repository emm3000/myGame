package com.emm.mygame.feature.town

import com.emm.mygame.core.projection.town.ReadyTime
import com.emm.mygame.core.projection.town.building.BlockReason
import com.emm.mygame.feature.town.building.PlaceCard
import kotlin.time.Duration

internal fun TownUiState.nearestReadyLeft(): Duration? {
    if (this !is TownUiState.Content) return null
    return places
        .mapNotNull { place: PlaceCard -> (place.block as? BlockReason.Resources)?.ready }
        .map(ReadyTime::remaining)
        .filter { left: Duration -> left > Duration.ZERO }
        .minOrNull()
}
