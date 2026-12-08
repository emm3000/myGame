package com.emm.mygame.core.model.report

import com.emm.mygame.core.model.town.news.TownNewsReadResult
import kotlin.time.Instant

interface ReportRepository {

    suspend fun read(): ReportReadResult

    suspend fun close(readAt: Instant): ReportCloseResult

    suspend fun news(): TownNewsReadResult
}
