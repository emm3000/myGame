package com.emm.mygame.ai.call.infrastructure

import com.emm.mygame.ai.call.domain.CallCandidate
import com.emm.mygame.ai.call.domain.CallDataset
import com.emm.mygame.ai.call.domain.CallExample
import com.emm.mygame.ai.call.domain.CallPhrase
import com.emm.mygame.ai.call.domain.CallPrompt
import com.emm.mygame.ai.call.domain.CallTurn
import com.emm.mygame.ai.call.domain.Exchange
import com.emm.mygame.ai.call.domain.ReplyKind
import com.emm.mygame.ai.call.domain.questionsIn
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.ModelParameters
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptBytes
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.domain.ReasoningEffort
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunPlan
import com.emm.mygame.ai.run.domain.Vendor
import com.emm.mygame.ai.run.infrastructure.GPT_OSS_20B
import com.emm.mygame.ai.run.infrastructure.PromptReader
import com.emm.mygame.ai.run.infrastructure.TEST_JSON
import com.emm.mygame.ai.run.infrastructure.productionLimitTable
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.fail
import java.nio.file.Path

private const val FIRST_LINE: String = "Dana: Finally! The client moved the demo to three o'clock today, " +
    "and you're not at your desk. What happened?\n"
private const val MOST_PROMPT_BYTES: Int = 1_500
private const val MOST_REPLY_CHARACTERS: Int = 300
private const val MOST_LINE_CHARACTERS: Int = 200
private const val RUN_TOKENS: Long = 54_227

private val file: Path =
    Path.of(System.getProperty("mygame.ai.datasets")).resolve("call").resolve("moved-demo-v1.json")

private val longestPhrases: List<CallPhrase> =
    listOf("break down", "figure out", "follow up").map { text -> CallPhrase(text, listOf(text), false) }

private val statedParameters = ModelParameters(
    maxCompletionTokens = 400,
    reasoningEffort = ReasoningEffort.Low,
    seed = 7,
    temperature = 0.8,
    topP = 1.0,
)

class CommittedCallTest {
    private val movedDemo: CallDataset by lazy { committedDataset() }

    private val prompt: CallPrompt by lazy { committedPrompt() }

    private val candidate: CallCandidate by lazy { CallCandidate(GPT_OSS_20B, prompt, statedParameters) }

    private val calls: List<List<CallExample>> by lazy { movedDemo.examples.chunked(3) }

    @Test
    fun `call-dana-1 with three phrases and the first line is 1 500 bytes or fewer`() {
        val replyBytes: Int = "Them: Hi\n".length

        val bytes: Int = listOf(false, true).maxOf { isLast: Boolean ->
            PromptBytes.of(prompt.render(CallTurn(emptyList(), "Hi", longestPhrases, isLast))).count - replyBytes
        }

        assertTrue(bytes <= MOST_PROMPT_BYTES, "the prompt is $bytes bytes")
    }

    @Test
    fun `call-dana-1 says the first line word for word right before the conversation, and the turn last`() {
        val template: String = prompt.template

        assertTrue(FIRST_LINE + "{{conversation}}\n" in template, "the first line opens the conversation")
        assertEquals(
            listOf("{{conversation}}", "{{unsaid}}", "{{goodbye}}"),
            Regex("""\{\{\w+}}""").findAll(template).map(MatchResult::value).toList(),
        )
        assertTrue(template.trimEnd().endsWith("{{goodbye}}"), "nothing follows the goodbye")
    }

    @Test
    fun `the first reply is at most 2 210 tokens and the sixth 4 810 at one token a byte`() {
        val longest = Exchange(reply = "r".repeat(MOST_REPLY_CHARACTERS), line = "l".repeat(MOST_LINE_CHARACTERS))

        val first: Long = tokensOf(CallTurn(emptyList(), longest.reply, longestPhrases, isLast = false))
        val sixth: Long = tokensOf(CallTurn(List(5) { longest }, longest.reply, longestPhrases, isLast = true))

        assertTrue(first <= 2_210, "the first reply is $first tokens")
        assertTrue(sixth <= 4_810, "the sixth reply is $sixth tokens")
    }

    @Test
    fun `moved-demo-v1 holds eight calls at their second, fourth and sixth reply, the sixth the last`() {
        val expectedIds: List<String> =
            (1..8).flatMap { call: Int -> listOf(2, 4, 6).map { reply: Int -> "call-$call-reply-$reply" } }

        assertEquals(expectedIds, movedDemo.examples.map { example -> example.id.value })
        calls.forEach { call: List<CallExample> ->
            assertEquals(listOf(1, 3, 5), call.map { example -> example.turn.exchanges.size })
            assertEquals(listOf(false, false, true), call.map { example -> example.turn.isLast })
        }
    }

    @Test
    fun `each example of a call goes on from the one before`() {
        val broken: List<String> = calls.flatMap { call: List<CallExample> ->
            call.zipWithNext().filterNot { (earlier: CallExample, later: CallExample) ->
                val past: List<Exchange> = later.turn.exchanges
                past.take(earlier.turn.exchanges.size) == earlier.turn.exchanges &&
                    past[earlier.turn.exchanges.size].reply == earlier.turn.reply &&
                    later.phrases == earlier.phrases
            }.map { (_, later: CallExample) -> later.id.value }
        }

        assertEquals(emptyList<String>(), broken)
    }

    @Test
    fun `the replies answered hold every kind`() {
        assertEquals(ReplyKind.entries.toSet(), movedDemo.examples.map(CallExample::kind).toSet())
    }

    @Test
    fun `each call asks for three phrases, and the unsaid are those no reply so far says`() {
        val threePhrases: List<CallExample> = movedDemo.examples.filter { example -> example.phrases.size == 3 }
        val wrong: List<String> = movedDemo.examples.filterNot { example: CallExample ->
            example.turn.unsaid == example.unsaidAfter(repliesOf(example))
        }.map { example -> example.id.value }

        assertEquals(movedDemo.examples, threePhrases)
        assertEquals(emptyList<String>(), wrong)
    }

    @Test
    fun `no call goes on after every phrase was said`() {
        val overBefore: List<String> = movedDemo.examples.filter { example: CallExample ->
            example.unsaidAfter(repliesOf(example).dropLast(1)).isEmpty()
        }.map { example -> example.id.value }

        assertEquals(emptyList<String>(), overBefore)
    }

    @Test
    fun `each scripted line is one Dana may say, with one question and no phrase still unsaid`() {
        val sixths: List<CallExample> = calls.map(List<CallExample>::last)
        val refused: List<String> = sixths.flatMap { example: CallExample ->
            example.turn.exchanges.filterIndexed { index: Int, exchange: Exchange ->
                val unsaid: List<CallPhrase> = example.unsaidAfter(repliesOf(example).take(index + 1))
                exchange.line.length > MOST_LINE_CHARACTERS ||
                    questionsIn(exchange.line) != 1 ||
                    unsaid.any { phrase: CallPhrase -> phrase.isSaidIn(exchange.line) }
            }.map(Exchange::line)
        }

        assertEquals(emptyList<String>(), refused)
    }

    @Test
    fun `no reply is over 300 characters or in the prompt`() {
        val replies: List<String> = calls.flatMap { call: List<CallExample> -> repliesOf(call.last()) }

        assertEquals(48, replies.toSet().size)
        assertEquals(emptyList<String>(), replies.filter { reply -> reply.length > MOST_REPLY_CHARACTERS })
        assertEquals(emptyList<String>(), replies.filter { reply -> reply.lowercase() in prompt.template.lowercase() })
    }

    @Test
    fun `the run's most under a cap of 24 requests and 95 000 tokens is 24 requests and at most 90 480 tokens`() {
        val plan = RunPlan(
            candidateCalls = movedDemo.examples.map { example -> candidate.callOn(example.turn) },
            retryCount = 0,
            candidateCap = RequestsAndTokens(requests = 24, tokens = 95_000),
        )

        val admitted: Outcome<RunPlan.Admitted> = plan.admit(productionLimitTable, Vendor("Groq"))

        val most: RequestsAndTokens = (admitted as Outcome.Success).value.most
        assertEquals(RequestsAndTokens(requests = 24, tokens = RUN_TOKENS), most)
        assertTrue(most.tokens <= 90_480, "the run is at most ${most.tokens} tokens")
    }

    private fun tokensOf(turn: CallTurn): Long {
        val row: ModelLimits = productionLimitTable.models.getValue(GPT_OSS_20B)
        return row.worstCaseOf(candidate.callOn(turn)).tokens
    }
}

private fun repliesOf(example: CallExample): List<String> =
    example.turn.exchanges.map(Exchange::reply) + example.turn.reply

private fun CallExample.unsaidAfter(replies: List<String>): List<CallPhrase> =
    phrases.filterNot { phrase: CallPhrase -> replies.any(phrase::isSaidIn) }

private fun committedPrompt(): CallPrompt {
    val reader = CallPromptReader(PromptReader(CommittedCallTest::class.java.classLoader))
    return when (val read: Outcome<CallPrompt> = reader.read(PromptId("call-dana-1"))) {
        is Outcome.Success -> read.value
        is Outcome.Failure -> fail("the prompt is unreadable: ${read.failure}")
    }
}

private fun committedDataset(): CallDataset =
    when (val read: Outcome<CallDataset> = CallDatasetReader(TEST_JSON).read(file)) {
        is Outcome.Success -> read.value
        is Outcome.Failure -> fail("$file is unreadable: ${read.failure}")
    }
