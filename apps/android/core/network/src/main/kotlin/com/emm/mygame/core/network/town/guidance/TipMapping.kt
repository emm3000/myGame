package com.emm.mygame.core.network.town.guidance

import com.emm.mygame.core.model.town.guidance.TipKind
import com.emm.mygame.core.network.generated.models.TownOverview

internal fun TownOverview.Tip.toTipKind(): TipKind? = when (this) {
    TownOverview.Tip.people -> TipKind.People
    TownOverview.Tip.seasons -> TipKind.Seasons
    TownOverview.Tip.waitingList -> TipKind.WaitingList
    TownOverview.Tip.office -> TipKind.Office
    TownOverview.Tip.jobs -> TipKind.Jobs
    TownOverview.Tip.fullStore -> TipKind.FullStore
    TownOverview.Tip.unknown_default_open_api -> null
}

internal fun TipKind.toWireTip(): String = when (this) {
    TipKind.People -> TownOverview.Tip.people
    TipKind.Seasons -> TownOverview.Tip.seasons
    TipKind.WaitingList -> TownOverview.Tip.waitingList
    TipKind.Office -> TownOverview.Tip.office
    TipKind.Jobs -> TownOverview.Tip.jobs
    TipKind.FullStore -> TownOverview.Tip.fullStore
}.value
