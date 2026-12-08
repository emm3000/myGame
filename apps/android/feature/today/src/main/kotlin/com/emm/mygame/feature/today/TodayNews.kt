package com.emm.mygame.feature.today

import com.emm.mygame.core.model.report.ReportCloseResult
import com.emm.mygame.core.model.report.ReportReadResult
import com.emm.mygame.core.model.report.ReportRepository
import com.emm.mygame.core.model.report.TownReport
import com.emm.mygame.core.model.town.news.TownNews
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Instant

internal class TodayNews(
    private val reports: ReportRepository,
    private val scope: CoroutineScope,
    private val clock: Clock,
    private val onChange: () -> Unit,
) {

    val whatHappened: TodayUiState.WhatHappened?
        get() = held?.let { (report: TownReport, receivedAt: Instant) ->
            whatHappenedOf(report.news.filter(::isUnclosed), receivedAt, close)
        }

    private var held: HeldReport? = null

    private var close: TodayUiState.NewsClose = TodayUiState.NewsClose.Idle

    private var closedUpTo: Instant = Instant.DISTANT_PAST

    private var reading: Job? = null

    fun read() {
        if (reading?.isActive == true) return
        reading = scope.launch {
            val answer: ReportReadResult.Read = reports.read() as? ReportReadResult.Read ?: return@launch
            held = HeldReport(answer.report, receivedAt = clock.now())
            if (close == TodayUiState.NewsClose.Unreachable) close = TodayUiState.NewsClose.Idle
            onChange()
        }
    }

    fun close() {
        if (whatHappened == null || close == TodayUiState.NewsClose.Waiting) return
        val drawnReadAt: Instant = held?.report?.readAt ?: return
        close = TodayUiState.NewsClose.Waiting
        onChange()
        scope.launch {
            when (reports.close(drawnReadAt)) {
                ReportCloseResult.Closed -> closed(drawnReadAt)
                ReportCloseResult.Unreachable -> close = TodayUiState.NewsClose.Unreachable
            }
            onChange()
        }
    }

    private fun closed(readAt: Instant) {
        closedUpTo = readAt
        close = TodayUiState.NewsClose.Idle
    }

    private fun isUnclosed(news: TownNews): Boolean = news.occurredAt > closedUpTo

    private data class HeldReport(val report: TownReport, val receivedAt: Instant)
}
