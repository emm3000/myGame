package com.emm.mygame.feature.town

import com.emm.mygame.core.model.town.TownLabel
import com.emm.mygame.core.model.town.guidance.TipKind
import com.emm.mygame.core.projection.town.building.StartStatus
import com.emm.mygame.core.ui.DurationMark
import com.emm.mygame.feature.town.building.PeopleLine
import com.emm.mygame.feature.town.building.PlaceCard
import com.emm.mygame.feature.town.building.StockLine
import com.emm.mygame.feature.town.building.WordsLine
import com.emm.mygame.feature.town.building.work.SlotLine
import com.emm.mygame.feature.town.building.work.StopStatus
import com.emm.mygame.feature.town.building.work.WaitingLine
import com.emm.mygame.feature.town.hiring.HiringLine
import com.emm.mygame.feature.town.naming.NamingStatus

sealed interface TownUiState {

    data object Loading : TownUiState

    data object Failed : TownUiState

    data class Naming(val name: String, val status: NamingStatus) : TownUiState

    data class Content(
        val name: String,
        val label: TownLabel,
        val stocks: List<StockLine>,
        val people: PeopleLine,
        val words: WordsLine,
        val season: SeasonLine?,
        val buildMark: DurationMark?,
        val slot: SlotLine,
        val waitingList: List<WaitingLine>,
        val places: List<PlaceCard>,
        val tip: TipKind?,
        val start: StartStatus,
        val stop: StopStatus,
        val hiring: HiringLine,
    ) : TownUiState
}
