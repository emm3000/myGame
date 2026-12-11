package com.emm.mygame.ai.run.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import java.time.Instant
import java.time.InstantSource
import java.util.concurrent.TimeUnit

private val smallCall: ModelCall = call(GPT_OSS_120B, promptBytes = 10, maxOutputTokens = 10)
private val halfMinuteOfTokensCall: ModelCall = call(GPT_OSS_120B, promptBytes = 3_000, maxOutputTokens = 1_000)
private val firstInstant: Instant = Instant.parse("2026-12-03T10:00:00Z")

@Timeout(value = 5, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class MinutePacerTest {
    @Test
    fun `in an empty minute a request may be sent now`() {
        val pacer = MinutePacer(modelLimits = groqFreePlanRow(), clock = InstantSource.fixed(firstInstant))

        val sendAt: Outcome<Instant> = pacer.book(call(GPT_OSS_120B, promptBytes = 100, maxOutputTokens = 100))

        assertEquals(Outcome.Success(firstInstant), sendAt)
    }

    @Test
    fun `thirty requests booked at one instant against 30 a minute put the 31st a full minute later, never earlier`() {
        val pacer = MinutePacer(modelLimits = groqFreePlanRow(), clock = InstantSource.fixed(firstInstant))
        repeat(30) { pacer.book(smallCall) }

        val sendAt: Outcome<Instant> = pacer.book(smallCall)

        assertEquals(Outcome.Success(firstInstant.plusSeconds(60)), sendAt)
    }

    @Test
    fun `a request that would pass the tokens a minute is sent a full minute after the requests that fill them`() {
        val pacer = MinutePacer(modelLimits = groqFreePlanRow(), clock = InstantSource.fixed(firstInstant))
        repeat(2) { pacer.book(halfMinuteOfTokensCall) }

        val sendAt: Outcome<Instant> = pacer.book(halfMinuteOfTokensCall)

        assertEquals(Outcome.Success(firstInstant.plusSeconds(60)), sendAt)
    }

    @Test
    fun `a request counts its prompt's tokens by the modelLimits's bytes per token plus its output cap`() {
        val fourBytesAToken = BytesPerToken.Measured(bytes = 4)
        val modelLimits: ModelLimits = groqFreePlanRow().copy(bytesPerToken = fourBytesAToken)
        val pacer = MinutePacer(modelLimits = modelLimits, clock = InstantSource.fixed(firstInstant))
        val halfMinuteOfTokens: ModelCall = call(GPT_OSS_120B, promptBytes = 12_000, maxOutputTokens = 1_000)
        repeat(2) { pacer.book(halfMinuteOfTokens) }

        val sendAt: Outcome<Instant> = pacer.book(halfMinuteOfTokens)

        assertEquals(Outcome.Success(firstInstant.plusSeconds(60)), sendAt)
    }

    @Test
    fun `a request is sent at the first instant enough booked ones leave the minute before it`() {
        val clock = SteppedClock(firstInstant)
        val pacer = MinutePacer(modelLimits = groqFreePlanRow(), clock = clock)
        pacer.book(halfMinuteOfTokensCall)
        clock.now = firstInstant.plusSeconds(30)
        pacer.book(halfMinuteOfTokensCall)
        clock.now = firstInstant.plusSeconds(40)

        val sendAt: Outcome<Instant> = pacer.book(halfMinuteOfTokensCall)

        assertEquals(Outcome.Success(firstInstant.plusSeconds(60)), sendAt)
    }

    @Test
    fun `a booked request counts from the instant it was booked for, not the instant it asked`() {
        val pacer = MinutePacer(modelLimits = groqFreePlanRow(), clock = InstantSource.fixed(firstInstant))
        repeat(60) { pacer.book(smallCall) }

        val sendAt: Outcome<Instant> = pacer.book(smallCall)

        assertEquals(Outcome.Success(firstInstant.plusSeconds(120)), sendAt)
    }

    @Test
    fun `a requests count whose limit a minute is none never delays a request`() {
        val modelLimits: ModelLimits =
            groqFreePlanRow().copy(perMinute = WindowLimits(requests = Limit.None, tokens = Limit.Of(8_000)))
        val pacer = MinutePacer(modelLimits = modelLimits, clock = InstantSource.fixed(firstInstant))
        repeat(99) { pacer.book(smallCall) }

        val sendAt: Outcome<Instant> = pacer.book(smallCall)

        assertEquals(Outcome.Success(firstInstant), sendAt)
    }

    @Test
    fun `a tokens count whose limit a minute is none never delays a request`() {
        val modelLimits: ModelLimits =
            groqFreePlanRow().copy(perMinute = WindowLimits(requests = Limit.Of(30), tokens = Limit.None))
        val pacer = MinutePacer(modelLimits = modelLimits, clock = InstantSource.fixed(firstInstant))
        repeat(29) { pacer.book(halfMinuteOfTokensCall) }

        val sendAt: Outcome<Instant> = pacer.book(halfMinuteOfTokensCall)

        assertEquals(Outcome.Success(firstInstant), sendAt)
    }

    @Test
    fun `a request is never booked before the last booking, though the requests before it have left the minute`() {
        val pacer = MinutePacer(modelLimits = groqFreePlanRow(), clock = InstantSource.fixed(firstInstant))
        repeat(31) { pacer.book(smallCall) }

        val sendAt: Outcome<Instant> = pacer.book(smallCall)

        assertEquals(Outcome.Success(firstInstant.plusSeconds(60)), sendAt)
    }

    @Test
    fun `a request over the modelLimits's minute on its own is refused and books nothing`() {
        val pacer = MinutePacer(modelLimits = groqFreePlanRow(), clock = InstantSource.fixed(firstInstant))
        val overMinuteCall: ModelCall = call(GPT_OSS_120B, promptBytes = 8_000, maxOutputTokens = 1_000)

        val refusal: Outcome<Instant> = pacer.book(overMinuteCall)

        val failure = RunFailure.RequestOverMinuteLimit(
            model = GPT_OSS_120B,
            request = RequestsAndTokens(requests = 1, tokens = 9_000),
            perMinute = groqFreePlanRow().perMinute,
        )
        assertEquals(Outcome.Failure(failure), refusal)
        val wholeMinuteOfTokensCall: ModelCall = call(GPT_OSS_120B, promptBytes = 4_000, maxOutputTokens = 4_000)
        assertEquals(Outcome.Success(firstInstant), pacer.book(wholeMinuteOfTokensCall))
    }
}

private class SteppedClock(var now: Instant) : InstantSource {
    override fun instant(): Instant = now
}
