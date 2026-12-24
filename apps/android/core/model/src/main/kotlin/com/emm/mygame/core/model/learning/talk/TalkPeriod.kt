package com.emm.mygame.core.model.learning.talk

import java.time.LocalDate
import java.time.ZoneId
import kotlin.time.Instant
import kotlin.time.toJavaInstant

private const val DAYS_AFTER_THE_FIRST: Long = 29

data class TalkPeriod(val firstDay: LocalDate, val lastDay: LocalDate, val finishedOn: List<LocalDate>) {

    val lastFinishedOn: LocalDate?
        get() = finishedOn.maxOrNull()
}

fun talkPeriodOf(log: TalkLog, zone: ZoneId): TalkPeriod? {
    val firstDay: LocalDate = log.periodStartedAt?.dayIn(zone) ?: return null
    val lastDay: LocalDate = firstDay.plusDays(DAYS_AFTER_THE_FIRST)
    val finishedOn: List<LocalDate> = log.finishedAt
        .map { finishedAt: Instant -> finishedAt.dayIn(zone) }
        .filter { day: LocalDate -> day in firstDay..lastDay }
    return TalkPeriod(firstDay, lastDay, finishedOn)
}

private fun Instant.dayIn(zone: ZoneId): LocalDate = toJavaInstant().atZone(zone).toLocalDate()
