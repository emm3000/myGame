package com.emm.mygame.core.model.town

import com.emm.mygame.core.model.town.building.TownWorkRepository

interface TownRepository :
    TownReader,
    TownFoundingRepository,
    TownWorkRepository {

    suspend fun readSentAfterNow(): TownReadResult
}
