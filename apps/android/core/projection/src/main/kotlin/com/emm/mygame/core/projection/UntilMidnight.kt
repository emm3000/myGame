package com.emm.mygame.core.projection

import java.time.LocalDate
import java.time.ZoneId
import kotlin.time.Duration
import kotlin.time.Instant
import kotlin.time.toJavaInstant
import kotlin.time.toKotlinInstant

fun untilMidnight(now: Instant, zone: ZoneId): Duration {
    val tomorrow: LocalDate = now.toJavaInstant().atZone(zone).toLocalDate().plusDays(1)
    return tomorrow.atStartOfDay(zone).toInstant().toKotlinInstant() - now
}
