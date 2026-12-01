package com.emm.mygame.core.model.town

import com.emm.mygame.core.testing.TestClock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ReadFollowerTest {

    private val start: Instant = Instant.parse("2026-12-01T10:00:00Z")

    private val unreachableThenEnded: List<ReadAnswer<Instant>> = listOf(ReadAnswer.Unreachable, ReadAnswer.Ended)

    @Test
    fun `after an unreachable read, rereads once the retry is due even when a read instant comes sooner`() = runTest {
        val follower: RecordingFollower = followerOn(isRetryCutShortByNextRead = false)

        follower.follow(first = start + 30.seconds, firstReadAt = start)

        assertEquals(listOf(start, start + failedReadRetry), follower.readTimes)
    }

    @Test
    fun `a retry cut short by the next read rereads at the next read instant when it comes sooner`() = runTest {
        val follower: RecordingFollower = followerOn(isRetryCutShortByNextRead = true)

        follower.follow(first = start + 30.seconds, firstReadAt = start)

        assertEquals(listOf(start, start + 30.seconds), follower.readTimes)
    }

    @Test
    fun `a retry cut short by the next read rereads once the retry is due when no read instant comes sooner`() =
        runTest {
            val follower: RecordingFollower = followerOn(isRetryCutShortByNextRead = true)

            follower.follow(first = start + 5.minutes, firstReadAt = start)

            assertEquals(listOf(start, start + failedReadRetry), follower.readTimes)
        }

    private fun TestScope.followerOn(isRetryCutShortByNextRead: Boolean): RecordingFollower =
        RecordingFollower(TestClock(testScheduler, start), unreachableThenEnded, isRetryCutShortByNextRead)

    private class RecordingFollower(
        private val clock: TestClock,
        answers: List<ReadAnswer<Instant>>,
        override val isRetryCutShortByNextRead: Boolean,
    ) : ReadFollower<Instant>() {

        private val pending: ArrayDeque<ReadAnswer<Instant>> = ArrayDeque(answers)

        val readTimes: MutableList<Instant> = mutableListOf()

        override fun now(): Instant = clock.now()

        override fun draw(held: Instant): Unit = Unit

        override suspend fun read(): ReadAnswer<Instant> {
            readTimes.add(now())
            return pending.removeFirst()
        }

        override fun nextReadAfter(held: Instant, now: Instant): Instant? =
            held.takeIf { readAt: Instant -> readAt > now }

        override fun repaintIn(held: Instant, now: Instant): Duration = 1.hours
    }
}
