package com.emm.mygame.navigation

import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

class PassingClock : Clock {

    private var passed: Duration = Duration.ZERO

    fun pass(time: Duration) {
        passed += time
    }

    override fun now(): Instant = Clock.System.now() + passed
}
