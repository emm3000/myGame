package com.emm.mygame.ai.sentencefeedback.application

import com.emm.mygame.ai.run.domain.CLOCK_STEP_BACK
import com.emm.mygame.ai.run.domain.ClockWait
import com.emm.mygame.ai.run.domain.GPT_OSS_120B
import com.emm.mygame.ai.run.domain.MovableClock
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RetryPolicy
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.RunHeader
import com.emm.mygame.ai.run.domain.SpendLedger
import com.emm.mygame.ai.run.domain.TEN_O_CLOCK
import com.emm.mygame.ai.run.domain.groqLimitTable
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackDataset
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackEntry
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackRecord
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackRecorder
import com.emm.mygame.ai.sentencefeedback.domain.JFLEG_V1
import com.emm.mygame.ai.sentencefeedback.domain.ModelFeedback
import com.emm.mygame.ai.sentencefeedback.domain.SentenceFeedback
import com.emm.mygame.ai.sentencefeedback.domain.answered
import com.emm.mygame.ai.sentencefeedback.domain.correctedExample
import com.emm.mygame.ai.sentencefeedback.domain.feedbackCandidate
import com.emm.mygame.ai.sentencefeedback.domain.naturalExample
import com.emm.mygame.ai.sentencefeedback.domain.offSchema
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant

private val dataset = FeedbackDataset(
    id = JFLEG_V1,
    examples = listOf(
        correctedExample(
            id = "tickets",
            sentence = "I need two ticket.",
            references = listOf("I need tickets."),
        ),
        naturalExample(id = "bakery", sentence = "The bakery is open today."),
    ),
)

private val roomyCap = RequestsAndTokens(requests = 10, tokens = 10_000)

class RunSentenceFeedbackTest {
    @Test
    fun `refuses a run whose most passes its cap before any request`() {
        val model = ScriptedFeedbackModel(emptyList())
        val scene = Scene(model)

        val outcome: Outcome<FeedbackRecord> = scene.execute(cap = RequestsAndTokens(requests = 1, tokens = 10_000))

        assertTrue((outcome as Outcome.Failure).failure is RunFailure.OverCap)
        assertEquals(emptyList<String>(), model.prompts)
        assertEquals(emptyList<String>(), scene.recorder.events)
    }

    @Test
    fun `records the header, each example's answer as it leaves the use case and a complete end`() {
        val sameWords: SentenceFeedback = SentenceFeedback.Corrected("i need two ticket .")
        val scene = Scene(ScriptedFeedbackModel(listOf(answered(sameWords), answered(SentenceFeedback.Natural))))

        val record: FeedbackRecord = (scene.execute(cap = roomyCap) as Outcome.Success).value

        assertEquals(listOf(answered(SentenceFeedback.Natural), answered(SentenceFeedback.Natural)), answersOf(record))
        assertEquals(RunEnd.Complete, record.end)
        assertEquals(listOf("header", "entry tickets", "entry bakery", "end Complete"), scene.recorder.events)
    }

    @Test
    fun `an answer off the schema is recorded and the run goes on`() {
        val scene = Scene(ScriptedFeedbackModel(listOf(offSchema(), answered(SentenceFeedback.Natural))))

        val record: FeedbackRecord = (scene.execute(cap = roomyCap) as Outcome.Success).value

        assertEquals(listOf(offSchema(), answered(SentenceFeedback.Natural)), answersOf(record))
        assertEquals(RunEnd.Complete, record.end)
    }

    @Test
    fun `a rate limit is asked again after its wait within the retry count`() {
        val limited: Outcome<ModelFeedback> =
            Outcome.Failure(RunFailure.RateLimited(GPT_OSS_120B, Duration.ofSeconds(5)))
        val answers: List<Outcome<ModelFeedback>> =
            listOf(limited, answered(SentenceFeedback.Unclear), answered(SentenceFeedback.Natural))
        val scene = Scene(ScriptedFeedbackModel(answers))

        val record: FeedbackRecord = (scene.execute(cap = roomyCap, retryCount = 1) as Outcome.Success).value

        assertEquals(listOf(answered(SentenceFeedback.Unclear), answered(SentenceFeedback.Natural)), answersOf(record))
        assertTrue(Instant.parse("2026-12-04T10:00:05Z") in scene.wait.instants)
    }

    @Test
    fun `a failure past the retry count stops the run and records the stop`() {
        val limited: Outcome<ModelFeedback> = Outcome.Failure(RunFailure.RateLimited(GPT_OSS_120B, null))
        val scene = Scene(ScriptedFeedbackModel(listOf(limited)))

        val record: FeedbackRecord = (scene.execute(cap = roomyCap, retryCount = 0) as Outcome.Success).value

        val stopped = RunEnd.Stopped(RunFailure.RetriesSpent(0, RunFailure.RateLimited(GPT_OSS_120B, null)))
        assertEquals(stopped, record.end)
        assertEquals(emptyList<FeedbackEntry>(), record.entries)
    }

    @Test
    fun `a clock that steps back between a request and its answer records a zero latency`() {
        val clock = MovableClock(TEN_O_CLOCK)
        val answers: List<Outcome<ModelFeedback>> = List(2) { answered(SentenceFeedback.Natural) }
        val scene = Scene(ScriptedFeedbackModel(answers) { clock.advanceBy(CLOCK_STEP_BACK) }, clock)

        val record: FeedbackRecord = (scene.execute(cap = roomyCap) as Outcome.Success).value

        assertEquals(RunEnd.Complete, record.end)
        assertEquals(listOf(Duration.ZERO, Duration.ZERO), record.entries.map(FeedbackEntry::latency))
    }
}

private fun answersOf(record: FeedbackRecord): List<Outcome<ModelFeedback>> = record.entries.map(FeedbackEntry::answer)

private class Scene(
    model: ScriptedFeedbackModel,
    clock: MovableClock = MovableClock(Instant.parse("2026-12-04T10:00:00Z")),
) {
    val wait = ClockWait(clock)
    val recorder = NotingFeedbackRecorder()
    private val useCase = RunSentenceFeedback(
        limits = groqLimitTable(),
        clock = clock,
        answering = AnswerSentence(model),
        wait = wait,
        recorder = recorder,
    )

    fun execute(cap: RequestsAndTokens, retryCount: Int = 0): Outcome<FeedbackRecord> = useCase.execute(
        SentenceFeedbackRun(
            candidate = feedbackCandidate(),
            dataset = dataset,
            ledger = SpendLedger(cap),
            retries = RetryPolicy(
                count = retryCount,
                defaultWait = Duration.ofSeconds(10),
                longestWait = Duration.ofMinutes(1),
            ),
        ),
    ) { _: RunHeader -> }
}

private class NotingFeedbackRecorder : FeedbackRecorder {
    private val _events: MutableList<String> = mutableListOf()
    val events: List<String> get() = _events

    override fun recordHeader(header: RunHeader): Outcome<Unit> {
        _events += "header"
        return Outcome.Success(Unit)
    }

    override fun recordEntry(entry: FeedbackEntry): Outcome<Unit> {
        _events += "entry ${entry.example.value}"
        return Outcome.Success(Unit)
    }

    override fun recordEnd(end: RunEnd): Outcome<Unit> {
        _events += "end $end"
        return Outcome.Success(Unit)
    }
}
