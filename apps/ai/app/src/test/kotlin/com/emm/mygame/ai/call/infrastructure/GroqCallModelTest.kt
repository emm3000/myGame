package com.emm.mygame.ai.call.infrastructure

import com.emm.mygame.ai.call.domain.CallRequest
import com.emm.mygame.ai.call.domain.ModelLine
import com.emm.mygame.ai.run.domain.ModelParameters
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.ReasoningEffort
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.TokenUsage
import com.emm.mygame.ai.run.infrastructure.GPT_OSS_20B
import com.emm.mygame.ai.run.infrastructure.GROQ_FAILED_GENERATION
import com.emm.mygame.ai.run.infrastructure.GROQ_FREE_PLAN_LIMITS
import com.emm.mygame.ai.run.infrastructure.GROQ_REFUSED_GENERATION
import com.emm.mygame.ai.run.infrastructure.GroqChat
import com.emm.mygame.ai.run.infrastructure.ReceivedRequest
import com.emm.mygame.ai.run.infrastructure.StubReply
import com.emm.mygame.ai.run.infrastructure.TEST_JSON
import com.emm.mygame.ai.run.infrastructure.VendorStub
import com.emm.mygame.ai.run.infrastructure.completionNaming
import com.emm.mygame.ai.run.infrastructure.groqFreePlanRow
import com.emm.mygame.ai.run.infrastructure.reply
import com.emm.mygame.ai.run.infrastructure.vendorRestClient
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tools.jackson.databind.JsonNode
import java.time.Duration

private val limitsWith99Left: Map<String, String> = GROQ_FREE_PLAN_LIMITS + ("x-ratelimit-remaining-requests" to "99")

private val request = CallRequest(
    model = GPT_OSS_20B,
    prompt = "Speak as Dana.\nThem: The login is broken.",
    parameters = ModelParameters(
        maxCompletionTokens = 400,
        reasoningEffort = ReasoningEffort.Low,
        seed = 7,
        temperature = 0.8,
        topP = 1.0,
    ),
)

class GroqCallModelTest {
    @Test
    fun `an answer names its line, the model served, its tokens and the requests left`() {
        val (answer: Outcome<ModelLine>, _) = answerTo(lineReply("""{\"line\": \"Who can fix it?\"}"""))

        val expected = ModelLine(
            line = "Who can fix it?",
            servedModel = GPT_OSS_20B,
            usage = TokenUsage.WithUsage(tokens = 1_026),
            promptTokens = 812,
            cachedTokens = null,
            completionTokens = 214,
            requestsLeft = 99,
        )
        assertEquals(Outcome.Success(expected), answer)
    }

    @Test
    fun `an answer with no line, or with more than a line, is off the schema and keeps the requests left`() {
        val offSchema: Outcome<ModelLine> =
            Outcome.Failure(RunFailure.AnswerOffSchema(GPT_OSS_20B, TokenUsage.WithUsage(1_026), requestsLeft = 99))

        assertEquals(offSchema, answerTo(lineReply("""{\"line\": null}""")).first)
        assertEquals(offSchema, answerTo(lineReply("""{\"line\": \"Hm.\", \"mood\": \"angry\"}""")).first)
        assertEquals(offSchema, answerTo(lineReply("Who can fix it?")).first)
    }

    @Test
    fun `a refused generation keeps the requests left`() {
        val (answer: Outcome<ModelLine>, _) = answerTo(reply(400, limitsWith99Left, GROQ_FAILED_GENERATION))

        val refused =
            RunFailure.AnswerOffSchema(GPT_OSS_20B, TokenUsage.NoUsage, GROQ_REFUSED_GENERATION, requestsLeft = 99)
        assertEquals(Outcome.Failure(refused), answer)
    }

    @Test
    fun `the request sends the prompt, the five parameters and a strict schema of the line alone`() {
        val (_, received: List<ReceivedRequest>) = answerTo(lineReply("""{\"line\": \"Bye.\"}"""))

        val body: JsonNode = TEST_JSON.readTree(received.single().body)
        val schema: JsonNode = body.path("response_format").path("json_schema")
        assertEquals(request.prompt, body.path("messages").path(0).path("content").stringValue())
        assertEquals(400, body.path("max_completion_tokens").intValue())
        assertEquals("low", body.path("reasoning_effort").stringValue())
        assertEquals(7, body.path("seed").intValue())
        assertEquals(0.8, body.path("temperature").doubleValue())
        assertEquals(1.0, body.path("top_p").doubleValue())
        assertEquals("caller_line", schema.path("name").stringValue())
        assertEquals(true, schema.path("strict").booleanValue())
        assertEquals("""{"line":{"type":"string"}}""", schema.path("schema").path("properties").toString())
    }
}

private fun lineReply(content: String): StubReply =
    reply(200, limitsWith99Left, completionNaming(GPT_OSS_20B.value, content))

private fun answerTo(stubReply: StubReply): Pair<Outcome<ModelLine>, List<ReceivedRequest>> =
    VendorStub(stubReply).use { stub: VendorStub ->
        val chat = GroqChat(
            client = vendorRestClient(stub.baseUrl, Duration.ofSeconds(5)),
            json = TEST_JSON,
            environment = { variable: String -> if (variable == "GROQ_API_KEY") "gsk_test_key" else null },
        )
        GroqCallModel(chat, TEST_JSON).lineOn(request, groqFreePlanRow()) to stub.requests
    }
