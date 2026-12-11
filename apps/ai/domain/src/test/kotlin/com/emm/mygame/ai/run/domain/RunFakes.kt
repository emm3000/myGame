package com.emm.mygame.ai.run.domain

import java.time.Duration
import java.time.Instant
import java.time.InstantSource

val TEN_O_CLOCK: Instant = Instant.parse("2026-12-03T10:00:00Z")

val DEFAULT_RETRY_WAIT: Duration = Duration.ofSeconds(20)

val LONGEST_RETRY_WAIT: Duration = Duration.ofMinutes(5)

val ANSWER_TIME: Duration = Duration.ofMillis(1_200)

val CLOCK_STEP_BACK: Duration = Duration.ofSeconds(-2)

class MovableClock(private var now: Instant) : InstantSource {
    override fun instant(): Instant = now

    fun advanceBy(span: Duration) {
        now = now.plus(span)
    }

    fun moveTo(instant: Instant) {
        now = maxOf(now, instant)
    }
}

class Journal {
    private val _events: MutableList<String> = mutableListOf()
    val events: List<String> get() = _events

    fun note(event: String) {
        _events += event
    }
}

class ClockWait(private val clock: MovableClock) : Wait {
    private val _instants: MutableList<Instant> = mutableListOf()
    val instants: List<Instant> get() = _instants

    override fun until(instant: Instant) {
        _instants += instant
        clock.moveTo(instant)
    }
}

fun ledgerOf(requests: Long, tokens: Long): SpendLedger = SpendLedger(RequestsAndTokens(requests, tokens))

fun parametersOfFourThousandTokensARequest(): ModelParameters = ModelParameters(
    maxCompletionTokens = 3_973,
    reasoningEffort = ReasoningEffort.Low,
    seed = 7,
    temperature = 0.0,
    topP = 1.0,
)
