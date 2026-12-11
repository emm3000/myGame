package com.emm.mygame.ai.sentencefeedback.infrastructure

import com.emm.mygame.ai.platform.infrastructure.commandline.ClockWait
import com.emm.mygame.ai.platform.infrastructure.commandline.MovableClock
import com.emm.mygame.ai.run.domain.DatasetId
import com.emm.mygame.ai.run.domain.ExampleId
import com.emm.mygame.ai.run.domain.ModelParameters
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.domain.ReasoningEffort
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RetryPolicy
import com.emm.mygame.ai.run.domain.RunHeader
import com.emm.mygame.ai.run.domain.SpendLedger
import com.emm.mygame.ai.run.infrastructure.GPT_OSS_120B
import com.emm.mygame.ai.run.infrastructure.GROQ_FAILED_GENERATION
import com.emm.mygame.ai.run.infrastructure.GROQ_FREE_PLAN_LIMITS
import com.emm.mygame.ai.run.infrastructure.GroqChat
import com.emm.mygame.ai.run.infrastructure.JsonLinesRecord
import com.emm.mygame.ai.run.infrastructure.TEST_JSON
import com.emm.mygame.ai.run.infrastructure.VendorStub
import com.emm.mygame.ai.run.infrastructure.completionNaming
import com.emm.mygame.ai.run.infrastructure.groqLimitTable
import com.emm.mygame.ai.run.infrastructure.reply
import com.emm.mygame.ai.run.infrastructure.runRecordFailures
import com.emm.mygame.ai.run.infrastructure.vendorRestClient
import com.emm.mygame.ai.sentencefeedback.application.AnswerSentence
import com.emm.mygame.ai.sentencefeedback.application.RunSentenceFeedback
import com.emm.mygame.ai.sentencefeedback.application.SentenceFeedbackRun
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackCandidate
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackDataset
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackExample
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackLabel
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackPrompt
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import tools.jackson.databind.JsonNode
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.time.Instant

private const val SENTENCE: String = "I need two ticket."
private const val SENTENCE_PROMPT_BYTES: Long = 48

private val prompt: Outcome<FeedbackPrompt> =
    FeedbackPrompt.of(PromptId("sentence-feedback-1"), "Check the sentence.\nSentence:\n{{sentence}}")

private val candidate = FeedbackCandidate(
    model = GPT_OSS_120B,
    prompt = (prompt as Outcome.Success).value,
    parameters = ModelParameters(
        maxCompletionTokens = 1_024,
        reasoningEffort = ReasoningEffort.Low,
        seed = 7,
        temperature = 0.0,
        topP = 1.0,
    ),
)

private val dataset = FeedbackDataset(
    id = DatasetId(name = "jfleg", version = 1),
    examples = listOf("tickets", "tickets-again").map { id: String ->
        FeedbackExample(
            id = ExampleId(id),
            sentence = SENTENCE,
            references = listOf("I need two tickets."),
            label = FeedbackLabel.Corrected,
        )
    },
)

class GroqFeedbackRunTest(@param:TempDir private val runs: Path) {
    @Test
    fun `the run goes on past a refused generation and keeps its reservation`() {
        val natural = """{\"kind\": \"natural\", \"correction\": null}"""
        val replies = listOf(
            reply(400, GROQ_FREE_PLAN_LIMITS, GROQ_FAILED_GENERATION),
            reply(200, GROQ_FREE_PLAN_LIMITS, completionNaming(GPT_OSS_120B.value, natural)),
        )
        val ledger = SpendLedger(RequestsAndTokens(requests = 10, tokens = 10_000))

        VendorStub(replies).use { stub: VendorStub -> runOn(stub, ledger) }

        val lines: List<String> = recordLines()
        val expected: String = """
            {"line":"entry","example":"tickets","kind":null,"correction":null,"failure":"AnswerOffSchema","servedModel":null,"usageTokens":null,"cachedTokens":null,"promptTokens":null,"completionTokens":null,"errorCode":"json_validate_failed","errorMessage":"Failed to generate JSON. Please adjust your prompt. See 'failed_generation' for more details.","failedGeneration":"{\"kind\": \"corrected\", \"correction\": \"I need two tick","latencyMs":0}
            {"line":"entry","example":"tickets-again","kind":"natural","correction":null,"failure":null,"servedModel":"openai/gpt-oss-120b","usageTokens":1026,"cachedTokens":null,"promptTokens":812,"completionTokens":214,"errorCode":null,"errorMessage":null,"failedGeneration":null,"latencyMs":0}
            {"line":"end","end":"complete","failure":null}
        """.trimIndent()
        assertEquals(expected, lines.drop(1).joinToString("\n"))
        val refusedReservation: Long = SENTENCE_PROMPT_BYTES + 1_024
        assertEquals(RequestsAndTokens(requests = 8, tokens = 10_000 - refusedReservation - 1_026), ledger.left())
    }

    @Test
    fun `a refused generation's entry keeps Groq's code, message and failed generation`() {
        val natural = """{\"kind\": \"natural\", \"correction\": null}"""
        val replies = listOf(
            reply(400, GROQ_FREE_PLAN_LIMITS, GROQ_FAILED_GENERATION),
            reply(200, GROQ_FREE_PLAN_LIMITS, completionNaming(GPT_OSS_120B.value, natural)),
        )

        VendorStub(replies).use { stub: VendorStub ->
            runOn(stub, SpendLedger(RequestsAndTokens(requests = 10, tokens = 10_000)))
        }

        val entries: List<JsonNode> = recordLines().map(TEST_JSON::readTree)
            .filter { line: JsonNode -> line.path("line").stringValue() == "entry" }
        val refusals: List<List<String?>> = entries.map { entry: JsonNode ->
            listOf("errorCode", "errorMessage", "failedGeneration").map { key: String ->
                entry.path(key).takeIf(JsonNode::isString)?.stringValue()
            }
        }
        val expected: List<List<String?>> = listOf(
            listOf(
                "json_validate_failed",
                "Failed to generate JSON. Please adjust your prompt. See 'failed_generation' for more details.",
                """{"kind": "corrected", "correction": "I need two tick""",
            ),
            listOf(null, null, null),
        )
        assertEquals(expected, refusals)
    }

    private fun recordLines(): List<String> =
        Files.list(runs).use { files -> Files.readAllLines(files.toList().single()) }

    private fun runOn(stub: VendorStub, ledger: SpendLedger) {
        val clock = MovableClock(Instant.parse("2026-12-11T10:00:00Z"))
        val chat = GroqChat(
            client = vendorRestClient(stub.baseUrl, Duration.ofMillis(500)),
            json = TEST_JSON,
            environment = { variable: String -> if (variable == "GROQ_API_KEY") "gsk_test_key" else null },
        )
        val feedback = RunSentenceFeedback(
            limits = groqLimitTable(),
            clock = clock,
            answering = AnswerSentence(GroqFeedbackModel(chat, TEST_JSON)),
            wait = ClockWait(clock),
            recorder = JsonLinesFeedbackRecorder(JsonLinesRecord(runs, TEST_JSON, runRecordFailures)),
        )
        val retries = RetryPolicy(count = 0, defaultWait = Duration.ofSeconds(10), longestWait = Duration.ofMinutes(1))
        feedback.execute(SentenceFeedbackRun(candidate, dataset, ledger, retries)) { _: RunHeader -> }
    }
}
