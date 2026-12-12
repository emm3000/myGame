package com.emm.mygame.core.model.town

import com.emm.mygame.core.model.town.building.TownWorkRepository
import com.emm.mygame.core.model.town.guidance.TownGuidanceRepository
import com.emm.mygame.core.model.town.hiring.TownHiringRepository
import com.emm.mygame.core.model.town.jobs.TownRegionRepository

interface TownRepository :
    TownRegionRepository,
    TownFoundingRepository,
    TownWorkRepository,
    TownHiringRepository,
    TownGuidanceRepository {

    suspend fun readSentAfterNow(): TownReadResult
}
