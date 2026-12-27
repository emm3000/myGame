package com.emm.mygame.ai.call.application

import com.emm.mygame.ai.call.domain.CallDataset
import com.emm.mygame.ai.call.domain.CallEntry
import com.emm.mygame.ai.call.domain.CallExample
import com.emm.mygame.ai.call.domain.CallModel
import com.emm.mygame.ai.call.domain.CallRecord
import com.emm.mygame.ai.call.domain.CallRecorder
import com.emm.mygame.ai.call.domain.CallRequest
import com.emm.mygame.ai.call.domain.ModelLine
import com.emm.mygame.ai.call.domain.SCRIPTED_CALLS
import com.emm.mygame.ai.call.domain.answeredLine
import com.emm.mygame.ai.call.domain.callCandidate
import com.emm.mygame.ai.call.domain.callExample
import com.emm.mygame.ai.call.domain.offSchemaLine
import com.emm.mygame.ai.run.domain.ANSWER_TIME
import com.emm.mygame.ai.run.domain.ClockWait
import com.emm.mygame.ai.run.domain.GPT_OSS_20B
import com.emm.mygame.ai.run.domain.GROQ
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.MovableClock
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptBytes
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RetryPolicy
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.RunHeader
import com.emm.mygame.ai.run.domain.SpendLedger
import com.emm.mygame.ai.run.domain.TEN_O_CLOCK
import com.emm.mygame.ai.run.domain.Vendor
import com.emm.mygame.ai.run.domain.groqLimitTable
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Duration

private val examples: List<CallExample> = listOf(callExample("second"), callExample("sixth", isLast = true))

private val roomyCap = RequestsAndTokens(requests = 10, tokens = 10_000)

class RunScriptedCallsTest {
    @Test
    fun `refuses a run whose most passes its cap before any request`() {
        val scene = Scene(emptyList())

        val outcome: Outcome<CallRecord> = scene.execute(RequestsAndTokens(requests = 1, tokens = 10_000))

        assertTrue((outcome as Outcome.Failure).failure is RunFailure.OverCap)
        assertEquals(emptyList<String>(), scene.model.prompts)
        assertEquals(emptyList<String>(), scene.recorder.events)
    }

    @Test
    fun `sends each turn's prompt once and records its bytes, its answer and its latency`() {
        val answers: List<Outcome<ModelLine>> = listOf(answeredLine("Who can fix it?"), answeredLine("Bye."))
        val scene = Scene(answers)

        val record: CallRecord = (scene.execute(roomyCap) as Outcome.Success).value

        val prompts: List<String> = examples.map { example -> callCandidate().prompt.render(example.turn) }
        val expected: List<CallEntry> = examples.indices.map { index: Int ->
            CallEntry(examples[index].id, PromptBytes.of(prompts[index]), answers[index], ANSWER_TIME)
        }
        assertEquals(prompts, scene.model.prompts)
        assertEquals(expected, record.entries)
        assertEquals(listOf("header", "entry second", "entry sixth", "end Complete"), scene.recorder.events)
    }

    @Test
    fun `an answer off the schema is recorded and the run goes on`() {
        val scene = Scene(listOf(offSchemaLine(), answeredLine("Bye.")))

        val record: CallRecord = (scene.execute(roomyCap) as Outcome.Success).value

        assertEquals(listOf(offSchemaLine(), answeredLine("Bye.")), record.entries.map(CallEntry::answer))
        assertEquals(RunEnd.Complete, record.end)
    }

    @Test
    fun `a rate limit with no retry left stops the run and records the stop`() {
        val limited = RunFailure.RateLimited(GPT_OSS_20B, null)
        val scene = Scene(listOf(Outcome.Failure(limited)))

        val record: CallRecord = (scene.execute(roomyCap) as Outcome.Success).value

        assertEquals(RunEnd.Stopped(RunFailure.RetriesSpent(0, limited)), record.end)
        assertEquals(emptyList<CallEntry>(), record.entries)
    }
}

private class Scene(answers: List<Outcome<ModelLine>>) {
    private val clock = MovableClock(TEN_O_CLOCK)
    val model = ScriptedCallModel(answers) { clock.advanceBy(ANSWER_TIME) }
    val recorder = NotingCallRecorder()
    private val useCase = RunScriptedCalls(groqLimitTable(), clock, model, ClockWait(clock), recorder)

    fun execute(cap: RequestsAndTokens): Outcome<CallRecord> = useCase.execute(
        ScriptedCallsRun(
            candidate = callCandidate(),
            dataset = CallDataset(SCRIPTED_CALLS, examples),
            ledger = SpendLedger(cap),
            retries = RetryPolicy(0, defaultWait = Duration.ofSeconds(10), longestWait = Duration.ofMinutes(1)),
        ),
    ) { _: RunHeader -> }
}

private class ScriptedCallModel(answers: List<Outcome<ModelLine>>, private val onRequest: () -> Unit) : CallModel {
    private val remaining: ArrayDeque<Outcome<ModelLine>> = ArrayDeque(answers)
    private val _prompts: MutableList<String> = mutableListOf()
    val prompts: List<String> get() = _prompts

    override val vendor: Vendor = GROQ

    override fun lineOn(request: CallRequest, limits: ModelLimits): Outcome<ModelLine> {
        _prompts += request.prompt
        onRequest()
        return remaining.removeFirst()
    }
}

private class NotingCallRecorder : CallRecorder {
    private val _events: MutableList<String> = mutableListOf()
    val events: List<String> get() = _events

    override fun recordHeader(header: RunHeader): Outcome<Unit> {
        _events += "header"
        return Outcome.Success(Unit)
    }

    override fun recordEntry(entry: CallEntry): Outcome<Unit> {
        _events += "entry ${entry.example.value}"
        return Outcome.Success(Unit)
    }

    override fun recordEnd(end: RunEnd): Outcome<Unit> {
        _events += "end $end"
        return Outcome.Success(Unit)
    }
}
