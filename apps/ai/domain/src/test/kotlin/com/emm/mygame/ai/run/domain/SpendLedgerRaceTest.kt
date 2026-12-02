package com.emm.mygame.ai.run.domain

import org.junit.jupiter.api.Assertions.assertEquals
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
private const val FITTING_COUNT: Int = 250
private const val RACE_COUNT: Int = 200

class SpendLedgerRaceTest {
    @RepeatedTest(RACE_COUNT)
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    fun `racing reservations from 8 threads reserve exactly as many as the cap fits`() {
        val most = MicroDollars(1_000)
        val ledger = SpendLedger(cap = MicroDollars(most.value * FITTING_COUNT))
        val pool: ExecutorService = Executors.newFixedThreadPool(THREAD_COUNT)
        val reservedCount: Int = try {
            race(pool) { ledger.reserve(most) is Outcome.Success }
        } finally {
            pool.shutdownNow()
        }
        val isPoolTerminated: Boolean = pool.awaitTermination(5, TimeUnit.SECONDS)

        assertEquals(FITTING_COUNT, reservedCount)
        assertTrue(isPoolTerminated)
    }

    private fun race(pool: ExecutorService, isReserved: () -> Boolean): Int {
        val start = CountDownLatch(1)
        val racers: List<Future<Int>> = List(THREAD_COUNT) {
            pool.submit(
                Callable {
                    start.await()
                    (1..ATTEMPT_COUNT / THREAD_COUNT).count { isReserved() }
                },
            )
        }
        start.countDown()
        return racers.sumOf { racer -> racer.get() }
    }
}
