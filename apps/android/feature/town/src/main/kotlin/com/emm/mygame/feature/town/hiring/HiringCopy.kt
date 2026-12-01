package com.emm.mygame.feature.town.hiring

import com.emm.mygame.core.model.town.hiring.TownHireKind
import com.emm.mygame.feature.town.R

internal fun hireNameOf(kind: TownHireKind): Int = when (kind) {
    TownHireKind.Worker -> R.string.town_office_name_worker
    TownHireKind.Truck -> R.string.town_office_name_truck
}

internal fun stopOfHireOf(kind: TownHireKind): Int = when (kind) {
    TownHireKind.Worker -> R.string.town_office_stop_of_worker
    TownHireKind.Truck -> R.string.town_office_stop_of_truck
}
