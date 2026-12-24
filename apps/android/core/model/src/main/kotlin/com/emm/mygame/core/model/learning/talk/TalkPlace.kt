package com.emm.mygame.core.model.learning.talk

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

enum class TalkPlace(val longest: Duration) {
    First(longest = 60.seconds),
    Second(longest = 45.seconds),
    Last(longest = 30.seconds),
}

val shortestTalkTake: Duration = 10.seconds
