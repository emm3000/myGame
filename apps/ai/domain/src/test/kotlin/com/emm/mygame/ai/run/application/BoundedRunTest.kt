package com.emm.mygame.ai.run.application

import com.emm.mygame.ai.run.domain.ClockWait
import com.emm.mygame.ai.run.domain.DEFAULT_RETRY_WAIT
import com.emm.mygame.ai.run.domain.GPT_OSS_120B
import com.emm.mygame.ai.run.domain.GROQ
import com.emm.mygame.ai.run.domain.Journal
import com.emm.mygame.ai.run.domain.LONGEST_RETRY_WAIT
import com.emm.mygame.ai.run.domain.ModelAnswer
import com.emm.mygame.ai.run.domain.MovableClock
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.Recorder
import com.emm.mygame.ai.run.domain.RequestEnd
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RetryPolicy
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.TEN_O_CLOCK
import com.emm.mygame.ai.run.domain.call
import com.emm.mygame.ai.run.domain.groqLimitTable
import com.emm.mygame.ai.run.domain.ledgerOf
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Duration

class BoundedRunTest {
    @Test
    fun `the run records the header before the first request and the end after the last`() {
        val scene = BoundedScene(StoppingAnswer.Dropped)

        scene.execute(answered(), answered())

        assertEquals(
            listOf("header 4 requests", "send 1", "entry 1", "send 2", "entry 2", "end Complete"),
            scene.journal.events,
        )
    }

    @Test
    fun `a failure that stops the run ends it Stopped with that failure and sends nothing after it`() {
        val scene = BoundedScene(StoppingAnswer.Dropped)
        val gone = RunFailure.ModelGone(GPT_OSS_120B)

        val ended: Outcome<RunEnded<String, String>> = scene.execute(Outcome.Failure(gone), answered())

        val stopped = RunEnd.Stopped(gone)
        assertEquals(Outcome.Success(RunEnded("header 4 requests", emptyList<String>(), stopped)), ended)
        assertEquals(listOf("header 4 requests", "send 1", "end $stopped"), scene.journal.events)
    }

    @Test
    fun `a spent retry count ends the run Stopped with the retries spent`() {
        val scene = BoundedScene(StoppingAnswer.Dropped)
        val unreachable = RunFailure.ModelUnreachable(GPT_OSS_120B)

        val ended: Outcome<RunEnded<String, String>> = scene.execute(Outcome.Failure(unreachable))

        val spent = RunFailure.RetriesSpent(retryCount = 1, last = unreachable)
        assertEquals(Outcome.Success(RunEnded("header 2 requests", emptyList<String>(), RunEnd.Stopped(spent))), ended)
    }

    @Test
    fun `a recorded stopping answer is recorded before the end`() {
        val scene = BoundedScene(StoppingAnswer.Recorded)
        val gone = RunFailure.ModelGone(GPT_OSS_120B)

        scene.execute(Outcome.Failure(gone), answered())

        assertEquals(
            listOf("header 4 requests", "send 1", "entry 1", "end ${RunEnd.Stopped(gone)}"),
            scene.journal.events,
        )
    }

    @Test
    fun `entries that send no request are recorded after the header and before the first request`() {
        val scene = BoundedScene(StoppingAnswer.Dropped)

        scene.execute(answered(), unsentEntries = listOf("gate failed"))

        assertEquals(
            listOf("header 2 requests", "entry gate failed", "send 1", "entry 1", "end Complete"),
            scene.journal.events,
        )
    }

    @Test
    fun `a run with no request admits nothing and ends complete`() {
        val scene = BoundedScene(StoppingAnswer.Dropped)

        val ended: Outcome<RunEnded<String, String>> = scene.execute(unsentEntries = listOf("gate failed"))

        assertEquals(Outcome.Success(RunEnded("header 0 requests", listOf("gate failed"), RunEnd.Complete)), ended)
    }
}

private data class Reply(override val usage: RequestEnd) : ModelAnswer

private fun answered(): Outcome<Reply> = Outcome.Success(Reply(RequestEnd.WithUsage(tokens = 500)))

private class JournalRecorder(private val journal: Journal) : Recorder<String, String> {
    override fun recordHeader(header: String): Outcome<Unit> = noted(header)

    override fun recordEntry(entry: String): Outcome<Unit> = noted("entry $entry")

    override fun recordEnd(end: RunEnd): Outcome<Unit> = noted("end $end")

    private fun noted(event: String): Outcome<Unit> {
        journal.note(event)
        return Outcome.Success(Unit)
    }
}

private class BoundedScene(stoppingAnswer: StoppingAnswer) {
    private val clock: MovableClock = MovableClock(TEN_O_CLOCK)
    val journal: Journal = Journal()
    private val run: BoundedRun<String, String> = BoundedRun(
        limits = groqLimitTable(),
        clock = clock,
        wait = ClockWait(clock),
        vendor = GROQ,
        recorder = JournalRecorder(journal),
        stoppingAnswer = stoppingAnswer,
    )

    fun execute(
        vararg answers: Outcome<Reply>,
        unsentEntries: List<String> = emptyList(),
    ): Outcome<RunEnded<String, String>> = run.execute(
        ledger = ledgerOf(requests = 10, tokens = 100_000),
        retries = RetryPolicy(count = 1, defaultWait = DEFAULT_RETRY_WAIT, longestWait = LONGEST_RETRY_WAIT),
        requests = answers.mapIndexed { index: Int, answer: Outcome<Reply> -> requestOn(index + 1, answer) },
        unsentEntries = unsentEntries,
        headerOf = { most: RequestsAndTokens -> "header ${most.requests} requests" },
        onAdmitted = {},
    )

    private fun requestOn(number: Int, answer: Outcome<Reply>): RunRequest<Reply, String> = RunRequest(
        call = call(model = GPT_OSS_120B, promptBytes = 2_000, maxOutputTokens = 1_000),
        send = {
            journal.note("send $number")
            clock.advanceBy(Duration.ofMillis(100))
            answer
        },
        entriesOf = { _: Outcome<Reply>, _: Duration -> listOf("$number") },
    )
}
