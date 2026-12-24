package com.emm.mygame.core.ui.voice

import com.emm.mygame.core.ui.wholeSecondsOf
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.delay

suspend fun countDownTake(longest: Duration, clock: Clock, draw: (left: Duration) -> Unit) {
    val endsAt: Instant = clock.now() + longest
    var left: Duration = longest
    while (left > Duration.ZERO) {
        val drawn: Duration = wholeSecondsOf(left).seconds
        draw(drawn)
        delay(left - drawn + 1.seconds)
        left = (endsAt - clock.now()).coerceAtMost(longest)
    }
    draw(Duration.ZERO)
}
