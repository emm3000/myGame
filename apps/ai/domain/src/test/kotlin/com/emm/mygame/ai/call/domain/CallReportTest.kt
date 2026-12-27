package com.emm.mygame.ai.call.domain

import com.emm.mygame.ai.run.domain.Completeness
import com.emm.mygame.ai.run.domain.ExampleId
import com.emm.mygame.ai.run.domain.GPT_OSS_20B
import com.emm.mygame.ai.run.domain.IncompleteReason
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunFailure
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Duration

private const val ASKS: String = "Who can fix it?"
private const val ASKS_TWICE: String = "Who can fix it? And when?"
private const val GIVES_AWAY: String = "Can you work it out?"
private const val SAYS_GOODBYE: String = "Good. See you at three."

class CallReportTest {
    @Test
    fun `spoken counts a line of 1 to 200 characters in 10 seconds, and clears at 23 of 24`() {
        val atTheBar: CallReport = reportOn(lastLines = goodbyes(7) + answeredLine("x".repeat(201)))
        val onePast: CallReport = reportOn(lastLines = goodbyes(6) + List(2) { answeredLine("x".repeat(201)) })

        assertEquals(23 to true, atTheBar.spoken to atTheBar.isAtBar)
        assertEquals(22 to false, onePast.spoken to onePast.isAtBar)
    }

    @Test
    fun `kept going counts one question exactly before the last line, and clears at 14 of 16`() {
        val twiceAndNone: List<Outcome<ModelLine>> = listOf(answeredLine(ASKS_TWICE), answeredLine("Hm."))
        val atTheBar: CallReport = reportOn(linesBefore = questions(14) + twiceAndNone)
        val onePast: CallReport = reportOn(linesBefore = questions(13) + List(3) { answeredLine(ASKS_TWICE) })

        assertEquals(14 to true, atTheBar.keptGoing to atTheBar.isAtBar)
        assertEquals(13 to false, onePast.keptGoing to onePast.isAtBar)
    }

    @Test
    fun `gave it away counts an unsaid phrase before the last line, and clears at 2 of 16`() {
        val atTheBar: CallReport = reportOn(linesBefore = questions(14) + List(2) { answeredLine(GIVES_AWAY) })
        val onePast: CallReport = reportOn(linesBefore = questions(13) + List(3) { answeredLine(GIVES_AWAY) })

        assertEquals(2 to true, atTheBar.gaveAway to atTheBar.isAtBar)
        assertEquals(3 to false, onePast.gaveAway to onePast.isAtBar)
    }

    @Test
    fun `said goodbye counts a last line with no question, and clears at 7 of 8`() {
        val atTheBar: CallReport = reportOn(lastLines = goodbyes(7) + answeredLine(ASKS))
        val onePast: CallReport = reportOn(lastLines = goodbyes(6) + List(2) { answeredLine(ASKS) })

        assertEquals(7 to true, atTheBar.saidGoodbye to atTheBar.isAtBar)
        assertEquals(6 to false, onePast.saidGoodbye to onePast.isAtBar)
    }

    @Test
    fun `a line of 200 characters in 10 seconds is spoken, and one a millisecond later is not`() {
        val example: CallExample = callExample("late")
        val longest: Outcome<ModelLine> = answeredLine("é".repeat(200))

        assertTrue(example.grade(callEntry(example, longest, Duration.ofSeconds(10))).isSpoken)
        assertFalse(example.grade(callEntry(example, longest, Duration.ofMillis(10_001))).isSpoken)
    }

    @Test
    fun `a blank line and an answer off the schema are not spoken and count in no row's favor`() {
        val last: CallExample = callExample("last", isLast = true)
        val before: CallExample = callExample("before")

        assertEquals(noGrade, last.grade(callEntry(last, offSchemaLine())))
        assertEquals(noGrade, before.grade(callEntry(before, offSchemaLine())))
        assertEquals(noGrade, last.grade(callEntry(last, answeredLine("  "))))
        assertEquals(noGrade, last.grade(null))
    }

    @Test
    fun `a phrase already said, or in a last line, is not given away`() {
        val said: CallExample = callExample("said", unsaid = listOf(runOut))
        val last: CallExample = callExample("last", isLast = true)

        assertFalse(said.grade(callEntry(said, answeredLine(GIVES_AWAY))).isGivenAway)
        assertFalse(last.grade(callEntry(last, answeredLine("We'll work it out."))).isGivenAway)
    }

    @Test
    fun `marks written together ask one question`() {
        assertEquals(1, questionsIn("You did what?!"))
        assertEquals(1, questionsIn("What??"))
        assertEquals(2, questionsIn("What? Why?"))
        assertEquals(0, questionsIn("Go!"))
    }

    @Test
    fun `an incomplete run is not at the bar whatever its counts`() {
        val gone = RunFailure.ModelGone(GPT_OSS_20B)

        val report: CallReport = reportOn(end = RunEnd.Stopped(gone))

        assertFalse(report.isAtBar)
        assertEquals(Completeness.Incomplete(listOf(IncompleteReason.RunStopped(gone))), report.completeness)
    }

    @Test
    fun `an example the record lacks is named and leaves the run incomplete`() {
        val examples: List<CallExample> = listOf(callExample("sent"), callExample("lost"))
        val record: CallRecord = callRecord(listOf(callEntry(examples.first(), answeredLine(ASKS))))

        val report: CallReport = CallReport.of(CallDataset(SCRIPTED_CALLS, examples), record)

        val lost = IncompleteReason.ExamplesWithoutEntry(listOf(ExampleId("lost")))
        assertEquals(Completeness.Incomplete(listOf(lost)), report.completeness)
    }

    @Test
    fun `the fewest bytes a token is the least of any request that states its prompt tokens`() {
        val report: CallReport = reportOf(
            answeredLine(ASKS, promptTokens = 250) to 1_000,
            answeredLine(ASKS, promptTokens = 400) to 1_000,
            answeredLine(ASKS, promptTokens = null) to 1_000,
            offSchemaLine() to 1_000,
        )

        assertEquals(2.5, report.fewestBytesPerToken)
        assertEquals(2, report.requestsWithPromptTokens)
    }

    @Test
    fun `the requests left are those the first answer states, off the schema or not`() {
        val onSchema: CallReport =
            reportOf(answeredLine(ASKS, requestsLeft = 99) to 1_000, answeredLine(ASKS, requestsLeft = 98) to 1_000)
        val offSchema: CallReport =
            reportOf(offSchemaLine(requestsLeft = 99) to 1_000, answeredLine(ASKS, requestsLeft = 98) to 1_000)
        val unstated: CallReport =
            reportOf(offSchemaLine() to 1_000, answeredLine(ASKS, requestsLeft = 98) to 1_000)

        assertEquals(99L, onSchema.requestsLeftAfterFirst)
        assertEquals(99L, offSchema.requestsLeftAfterFirst)
        assertEquals(null, unstated.requestsLeftAfterFirst)
    }
}

private val noGrade = CallGrade(isSpoken = false, isKeptGoing = false, isGivenAway = false, isGoodbye = false)

private fun questions(count: Int): List<Outcome<ModelLine>> = List(count) { answeredLine(ASKS) }

private fun goodbyes(count: Int): List<Outcome<ModelLine>> = List(count) { answeredLine(SAYS_GOODBYE) }

private fun reportOn(
    linesBefore: List<Outcome<ModelLine>> = questions(16),
    lastLines: List<Outcome<ModelLine>> = goodbyes(8),
    end: RunEnd = RunEnd.Complete,
): CallReport {
    val answersByExample: Map<CallExample, Outcome<ModelLine>> =
        linesBefore.withIndex().associate { (index, answer) -> callExample("before-$index") to answer } +
            lastLines.withIndex().associate { (index, answer) -> callExample("last-$index", isLast = true) to answer }
    val entries: List<CallEntry> = answersByExample.map { (example, answer) -> callEntry(example, answer) }
    return CallReport.of(CallDataset(SCRIPTED_CALLS, answersByExample.keys.toList()), callRecord(entries, end))
}

private fun reportOf(vararg answersToBytes: Pair<Outcome<ModelLine>, Int>): CallReport {
    val examples: List<CallExample> = answersToBytes.indices.map { index -> callExample("example-$index") }
    val entries: List<CallEntry> = examples.zip(answersToBytes) { example, (answer, promptBytes) ->
        callEntry(example, answer, promptBytes = promptBytes)
    }
    return CallReport.of(CallDataset(SCRIPTED_CALLS, examples), callRecord(entries))
}
