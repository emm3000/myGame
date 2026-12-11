package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.drafting.domain.ModelDrafts
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.TokenUsage
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.infrastructure.ReceivedRequest
import com.emm.mygame.ai.run.infrastructure.StubReply
import com.emm.mygame.ai.run.infrastructure.VendorStub
import com.emm.mygame.ai.run.infrastructure.vendorRestClient
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.net.ServerSocket
import java.net.URI
import java.time.Duration

class GeminiDraftModelTest {
    private val testKey: (String) -> String? = { variable: String ->
        if (variable == "GEMINI_API_KEY") "AIza_test_key" else null
    }

    private val responseUsage: TokenUsage = TokenUsage.WithUsage(tokens = 2_667)

    private fun adapterOn(baseUrl: URI, environment: (String) -> String?): GeminiDraftModel = GeminiDraftModel(
        client = vendorRestClient(baseUrl, Duration.ofMillis(500)),
        json = JsonMapper.builder().build(),
        environment = environment,
    )

    private fun answerTo(stubReply: StubReply): Pair<Outcome<ModelDrafts>, List<ReceivedRequest>> =
        VendorStub(stubReply).use { stub: VendorStub ->
            adapterOn(stub.baseUrl, testKey).draftsOn(draftRequest()) to stub.requests
        }

    private fun answerWith(text: String, modelVersion: String = "gemini-4-hydrogen"): Outcome<ModelDrafts> =
        answerTo(geminiReply(200, generateContentNaming(modelVersion, text))).first

    @Test
    fun `a 200 whose text holds three sentences answers them, the model its response names and its usage`() {
        val text: String = sentencesText("Give me a minute.", "Can you give her a hand?", "I'll give it back.")

        val outcome: Outcome<ModelDrafts> = answerWith(text)

        val expected = ModelDrafts(
            sentences = listOf("Give me a minute.", "Can you give her a hand?", "I'll give it back."),
            servedModel = HYDROGEN,
            usage = responseUsage,
        )
        assertEquals(Outcome.Success(expected), outcome)
    }

    @Test
    fun `a modelVersion other than the request's model answers a failure naming both`() {
        val text: String = sentencesText("Give me a minute.", "Give it here.", "Give up.")

        val outcome: Outcome<ModelDrafts> = answerWith(text, modelVersion = "gemini-4-helium")

        val expected = RunFailure.ServedOtherModel(HYDROGEN, ModelId("gemini-4-helium"))
        assertEquals(Outcome.Failure(expected), outcome)
    }

    @Test
    fun `an answer of two sentences is off the schema, with the response's usage`() {
        val outcome: Outcome<ModelDrafts> = answerWith(sentencesText("Give me a minute.", "Give it here."))

        assertEquals(Outcome.Failure(RunFailure.AnswerOffSchema(HYDROGEN, responseUsage)), outcome)
    }

    @Test
    fun `an answer with a key the schema does not name is off the schema`() {
        val text = """{"sentences": ["Give me a minute.", "Give it here.", "Give up."], "gappedFrame": "___ up."}"""

        val outcome: Outcome<ModelDrafts> = answerWith(text)

        assertEquals(Outcome.Failure(RunFailure.AnswerOffSchema(HYDROGEN, responseUsage)), outcome)
    }

    @Test
    fun `an answer holding a blank sentence or a sentence that is not text is off the schema`() {
        val texts: List<String> = listOf(
            """{"sentences": ["Give me a minute.", " ", "Give up."]}""",
            """{"sentences": ["Give me a minute.", 3, "Give up."]}""",
        )

        val outcomes: List<Outcome<ModelDrafts>> = texts.map { text: String -> answerWith(text) }

        assertEquals(List(2) { Outcome.Failure(RunFailure.AnswerOffSchema(HYDROGEN, responseUsage)) }, outcomes)
    }

    @Test
    fun `text that is not JSON is off the schema, with the response's usage`() {
        val outcome: Outcome<ModelDrafts> = answerWith("Give me a minute.")

        assertEquals(Outcome.Failure(RunFailure.AnswerOffSchema(HYDROGEN, responseUsage)), outcome)
    }

    @Test
    fun `a 429 answers a rate limit with the retry delay its RetryInfo names, rounded up to the second`() {
        val (outcome: Outcome<ModelDrafts>, received: List<ReceivedRequest>) =
            answerTo(geminiReply(429, geminiError(429, "RESOURCE_EXHAUSTED", "16.2s")))

        assertEquals(Outcome.Failure(RunFailure.RateLimited(HYDROGEN, Duration.ofSeconds(17))), outcome)
        assertEquals(1, received.size)
    }

    @Test
    fun `a retry delay past the largest Long of seconds is refused as no wait, never wrapped`() {
        val delays: List<String> = listOf("9223372036854775807s", "9223372036854775808s", "18446744073709551615s")

        val outcomes: List<Outcome<ModelDrafts>> = delays.map { delay: String ->
            answerTo(geminiReply(429, geminiError(429, "RESOURCE_EXHAUSTED", delay))).first
        }

        val expected: List<Outcome<ModelDrafts>> = listOf(
            Outcome.Failure(RunFailure.RateLimited(HYDROGEN, Duration.ofSeconds(Long.MAX_VALUE))),
            Outcome.Failure(RunFailure.RateLimited(HYDROGEN, null)),
            Outcome.Failure(RunFailure.RateLimited(HYDROGEN, null)),
        )
        assertEquals(expected, outcomes)
    }

    @Test
    fun `a 429 with no RetryInfo answers a rate limit naming no wait`() {
        val (outcome: Outcome<ModelDrafts>, _) =
            answerTo(geminiReply(429, geminiError(429, "RESOURCE_EXHAUSTED", null)))

        assertEquals(Outcome.Failure(RunFailure.RateLimited(HYDROGEN, null)), outcome)
    }

    @Test
    fun `a 404 for a removed model answers a gone model`() {
        val (outcome: Outcome<ModelDrafts>, _) = answerTo(geminiReply(404, geminiError(404, "NOT_FOUND", null)))

        assertEquals(Outcome.Failure(RunFailure.ModelGone(HYDROGEN)), outcome)
    }

    @Test
    fun `a 5xx answers an unreachable model after one request, never retried`() {
        val (outcome: Outcome<ModelDrafts>, received: List<ReceivedRequest>) =
            answerTo(geminiReply(503, geminiError(503, "UNAVAILABLE", null)))

        assertEquals(Outcome.Failure(RunFailure.ModelUnreachable(HYDROGEN)), outcome)
        assertEquals(1, received.size)
    }

    @Test
    fun `a rejected request keeps its status and error code`() {
        val (outcome: Outcome<ModelDrafts>, _) =
            answerTo(geminiReply(400, geminiError(400, "INVALID_ARGUMENT", null)))

        assertEquals(Outcome.Failure(RunFailure.RequestRejected(HYDROGEN, 400, "INVALID_ARGUMENT")), outcome)
    }

    @Test
    fun `a refused connection answers an unreachable model`() {
        val closedPort: Int = ServerSocket(0).use { socket: ServerSocket -> socket.localPort }

        val outcome: Outcome<ModelDrafts> =
            adapterOn(URI("http://127.0.0.1:$closedPort"), testKey).draftsOn(draftRequest())

        assertEquals(Outcome.Failure(RunFailure.ModelUnreachable(HYDROGEN)), outcome)
    }

    @Test
    fun `the request states output cap, thinking level, seed, temperature, top-p and a schema of three sentences`() {
        val text: String = sentencesText("Give me a minute.", "Give it here.", "Give up.")

        val (_, received: List<ReceivedRequest>) =
            answerTo(geminiReply(200, generateContentNaming("gemini-4-hydrogen", text)))

        val request: ReceivedRequest = received.single()
        val body: JsonNode = JsonMapper.builder().build().readTree(request.body)
        val config: JsonNode = body.path("generationConfig")
        val schema: JsonNode = config.path("responseJsonSchema")
        val sentences: JsonNode = schema.path("properties").path("sentences")
        assertEquals("/v1beta/models/gemini-4-hydrogen:generateContent", request.path)
        assertEquals("AIza_test_key", request.apiKey)
        assertEquals(null, request.authorization)
        assertEquals("application/json", request.contentType)
        assertEquals("user", body.path("contents").path(0).path("role").asString())
        assertEquals(draftRequest().prompt, body.path("contents").path(0).path("parts").path(0).path("text").asString())
        assertEquals(8_000, config.path("maxOutputTokens").asInt())
        assertEquals("medium", config.path("thinkingConfig").path("thinkingLevel").asString())
        assertEquals(11L, config.path("seed").asLong())
        assertEquals(1.0, config.path("temperature").asDouble())
        assertEquals(0.95, config.path("topP").asDouble())
        assertEquals("application/json", config.path("responseMimeType").asString())
        assertEquals("object", schema.path("type").asString())
        assertEquals(false, schema.path("additionalProperties").asBoolean(true))
        assertEquals(listOf("sentences"), schema.path("required").values().map(JsonNode::asString))
        assertEquals("array", sentences.path("type").asString())
        assertEquals("string", sentences.path("items").path("type").asString())
        assertEquals(3, sentences.path("minItems").asInt())
        assertEquals(3, sentences.path("maxItems").asInt())
    }

    @Test
    fun `an unset or empty key answers a failure naming GEMINI_API_KEY and sends nothing`() {
        val lookups: List<(String) -> String?> = listOf({ _: String -> null }, { _: String -> "" })

        val (outcomes: List<Outcome<ModelDrafts>>, received: List<ReceivedRequest>) =
            VendorStub(geminiReply(200, "{}")).use { stub: VendorStub ->
                lookups.map { lookup -> adapterOn(stub.baseUrl, lookup).draftsOn(draftRequest()) } to stub.requests
            }

        assertEquals(List(2) { Outcome.Failure(RunFailure.KeyMissing("GEMINI_API_KEY")) }, outcomes)
        assertEquals(emptyList<ReceivedRequest>(), received)
    }
}
