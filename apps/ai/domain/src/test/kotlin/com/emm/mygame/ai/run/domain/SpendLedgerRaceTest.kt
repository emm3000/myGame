package com.emm.mygame.ai.run.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.RepeatedTest
import org.junit.jupiter.api.Timeout
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit

private const val THREAD_COUNT: Int = 8
private const val ATTEMPT_COUNT: Int = 1_000
private const val ATTEMPTS_ON_EACH_THREAD: Int = ATTEMPT_COUNT / THREAD_COUNT
private const val FITTING_COUNT: Long = 250
private const val RACE_COUNT: Int = 200
private const val TOKENS_A_REQUEST: Long = 3
private const val TOKENS_USED: Long = 1
private const val SETTLED_COUNT: Int = 500

class SpendLedgerRaceTest {
    @RepeatedTest(RACE_COUNT)
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    fun `racing reservations from 8 threads reserve exactly as many as the cap fits by requests`() {
        val ledger = SpendLedger(cap = RequestsAndTokens(requests = FITTING_COUNT, tokens = Long.MAX_VALUE))

        val reservedCount: Int = raceOnPool(ATTEMPTS_ON_EACH_THREAD) { _: Int ->
            if (ledger.reserve(tokens = TOKENS_A_REQUEST) is Outcome.Success) 1 else 0
        }

        assertEquals(FITTING_COUNT, reservedCount.toLong())
    }

    @RepeatedTest(RACE_COUNT)
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    fun `racing reservations from 8 threads reserve exactly as many as the cap fits by tokens`() {
        val cap = RequestsAndTokens(requests = Long.MAX_VALUE, tokens = TOKENS_A_REQUEST * FITTING_COUNT)
        val ledger = SpendLedger(cap = cap)

        val reservedCount: Int = raceOnPool(ATTEMPTS_ON_EACH_THREAD) { _: Int ->
            if (ledger.reserve(tokens = TOKENS_A_REQUEST) is Outcome.Success) 1 else 0
        }

        assertEquals(FITTING_COUNT, reservedCount.toLong())
    }

    @RepeatedTest(RACE_COUNT)
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    fun `what is left is never read with one count moved and not the other`() {
        val cap = RequestsAndTokens(requests = ATTEMPT_COUNT.toLong(), tokens = TOKENS_A_REQUEST * ATTEMPT_COUNT)
        val ledger = SpendLedger(cap = cap)

        val halfMovedReadCount: Int = raceOnPool(ATTEMPTS_ON_EACH_THREAD) { _: Int ->
            ledger.reserve(tokens = TOKENS_A_REQUEST)
            val left: RequestsAndTokens = ledger.left()
            if (left.tokens == left.requests * TOKENS_A_REQUEST) 0 else 1
        }

        assertEquals(0, halfMovedReadCount)
    }

    @RepeatedTest(RACE_COUNT)
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    fun `racing reserves and settles from 8 threads count each request once and each usage once`() {
        val cap = RequestsAndTokens(requests = ATTEMPT_COUNT.toLong(), tokens = TOKENS_A_REQUEST * ATTEMPT_COUNT)
        val ledger = SpendLedger(cap = cap)

        val settledCount: Int = raceOnPool(ATTEMPTS_ON_EACH_THREAD) { _: Int ->
            val outcome: Outcome<SpendLedger.Reservation> = ledger.reserve(tokens = TOKENS_A_REQUEST)
            if (outcome is Outcome.Success) outcome.value.settle(RequestEnd.WithUsage(tokens = TOKENS_USED))
            if (outcome is Outcome.Success) 1 else 0
        }

        assertEquals(ATTEMPT_COUNT, settledCount)
        val leftAfterUsage = RequestsAndTokens(requests = 0, tokens = cap.tokens - TOKENS_USED * ATTEMPT_COUNT)
        assertEquals(leftAfterUsage, ledger.left())
    }

    @RepeatedTest(RACE_COUNT)
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    fun `settles racing on one reservation from 8 threads settle it once and give back once`() {
        val cap = RequestsAndTokens(requests = SETTLED_COUNT.toLong(), tokens = TOKENS_A_REQUEST * SETTLED_COUNT)
        val ledger = SpendLedger(cap = cap)
        val reservations: List<SpendLedger.Reservation> = List(SETTLED_COUNT) { reserved(ledger) }

        val settledCount: Int = raceOnPool(SETTLED_COUNT) { index: Int ->
            if (reservations[index].settle(RequestEnd.WithUsage(tokens = TOKENS_USED)) is Outcome.Success) 1 else 0
        }

        assertEquals(SETTLED_COUNT, settledCount)
        val leftAfterUsage = RequestsAndTokens(requests = 0, tokens = cap.tokens - TOKENS_USED * SETTLED_COUNT)
        assertEquals(leftAfterUsage, ledger.left())
    }

    private fun reserved(ledger: SpendLedger): SpendLedger.Reservation {
        val outcome: Outcome<SpendLedger.Reservation> = ledger.reserve(tokens = TOKENS_A_REQUEST)
        assertInstanceOf(Outcome.Success::class.java, outcome)
        return (outcome as Outcome.Success).value
    }

    private fun raceOnPool(attemptsOnEachThread: Int, attempt: (Int) -> Int): Int {
        val pool: ExecutorService = Executors.newFixedThreadPool(THREAD_COUNT)
        val total: Int = try {
            race(pool, attemptsOnEachThread, attempt)
        } finally {
            pool.shutdownNow()
        }
        assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS))
        return total
    }

    private fun race(pool: ExecutorService, attemptsOnEachThread: Int, attempt: (Int) -> Int): Int {
        val start = CountDownLatch(1)
        val racers: List<Future<Int>> = List(THREAD_COUNT) {
            pool.submit(
                Callable {
                    start.await()
                    (0 until attemptsOnEachThread).sumOf(attempt)
                },
            )
        }
        start.countDown()
        return racers.sumOf { racer: Future<Int> -> racer.get() }
    }
}
