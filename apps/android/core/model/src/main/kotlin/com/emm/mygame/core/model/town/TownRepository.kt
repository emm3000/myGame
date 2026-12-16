package com.emm.mygame.core.model.town

import com.emm.mygame.core.model.town.building.TownWorkRepository
import com.emm.mygame.core.model.town.guidance.TownGuidanceRepository
import com.emm.mygame.core.model.town.hiring.TownHiringRepository

interface TownRepository :
    TownReader,
    TownFoundingRepository,
    TownWorkRepository,
    TownHiringRepository,
    TownGuidanceRepository {

    suspend fun readSentAfterNow(): TownReadResult
}
