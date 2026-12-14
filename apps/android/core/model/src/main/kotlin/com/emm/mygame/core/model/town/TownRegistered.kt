package com.emm.mygame.core.model.town

import com.emm.mygame.core.model.town.building.TownBuildingKind

data class TownRegistered(val raisedPlaces: List<RaisedPlace>) {

    data class RaisedPlace(val kind: TownBuildingKind, val levelBefore: Int)

    companion object {
        val nothing: TownRegistered = TownRegistered(raisedPlaces = emptyList())
    }
}

fun registeredBetween(previous: TownSnapshot, next: TownSnapshot): TownRegistered = TownRegistered(
    raisedPlaces = next.buildings.mapNotNull { place: TownSnapshot.Building -> previous.raisedPlaceOf(place) },
)

private fun TownSnapshot.raisedPlaceOf(place: TownSnapshot.Building): TownRegistered.RaisedPlace? {
    val levelBefore: Int = buildings.firstOrNull { held: TownSnapshot.Building -> held.kind == place.kind }?.level
        ?: return null
    return if (place.level > levelBefore) TownRegistered.RaisedPlace(place.kind, levelBefore) else null
}
