package com.emm.mygame.ai.run.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.RepeatedTest
import org.junit.jupiter.api.Timeout
import java.time.Instant
import java.time.InstantSource
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit

private const val THREAD_COUNT: Int = 8
private const val BOOKING_COUNT: Int = 120
private const val BOOKINGS_ON_EACH_THREAD: Int = BOOKING_COUNT / THREAD_COUNT
private const val REQUESTS_A_MINUTE: Int = 30
private const val RACE_COUNT: Int = 200
private val firstInstant: Instant = Instant.parse("2026-12-03T10:00:00Z")
private val smallCall: ModelCall = call(GPT_OSS_120B, promptBytes = 10, maxOutputTokens = 10)

class MinutePacerRaceTest {
    @RepeatedTest(value = RACE_COUNT, failureThreshold = 1)
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    fun `racing bookings from 8 threads against 30 a minute leave no 60 seconds holding more than 30`() {
        val pacer = MinutePacer(row = groqFreePlanRow(), clock = InstantSource.fixed(firstInstant))

        val sendAts: List<Instant> = raceOnPool { pacer.book(smallCall) }

        assertEquals(BOOKING_COUNT, sendAts.size)
        assertEquals(REQUESTS_A_MINUTE, mostInAnyMinute(sendAts))
    }

    private fun mostInAnyMinute(sendAts: List<Instant>): Int = sendAts.maxOf { from: Instant ->
        sendAts.count { sendAt: Instant -> !sendAt.isBefore(from) && sendAt.isBefore(from.plusSeconds(60)) }
    }

    private fun raceOnPool(booking: () -> Outcome<Instant>): List<Instant> {
        val pool: ExecutorService = Executors.newFixedThreadPool(THREAD_COUNT) { racer: Runnable ->
            Thread(racer).apply { isDaemon = true }
        }
        val sendAts: List<Instant> = try {
            race(pool, booking)
        } finally {
            pool.shutdownNow()
        }
        assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS))
        return sendAts
    }

    private fun race(pool: ExecutorService, booking: () -> Outcome<Instant>): List<Instant> {
        val start = CountDownLatch(1)
        val racers: List<Future<List<Instant>>> = List(THREAD_COUNT) {
            pool.submit(
                Callable {
                    start.await()
                    List(BOOKINGS_ON_EACH_THREAD) { (booking() as Outcome.Success).value }
                },
            )
        }
        start.countDown()
        return racers.flatMap { racer: Future<List<Instant>> -> racer.get() }
    }
}
