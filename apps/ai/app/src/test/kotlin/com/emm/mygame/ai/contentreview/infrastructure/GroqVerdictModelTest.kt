package com.emm.mygame.ai.contentreview.infrastructure

import com.emm.mygame.ai.contentreview.domain.ModelVerdict
import com.emm.mygame.ai.contentreview.domain.Verdict
import com.emm.mygame.ai.run.domain.Limit
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.TokenUsage
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.infrastructure.GPT_OSS_120B
import com.emm.mygame.ai.run.infrastructure.GROQ_ERROR_WITHOUT_CODE
import com.emm.mygame.ai.run.infrastructure.GROQ_FAILED_GENERATION
import com.emm.mygame.ai.run.infrastructure.GROQ_REFUSED_GENERATION
import com.emm.mygame.ai.run.infrastructure.GROQ_FREE_PLAN_LIMITS
import com.emm.mygame.ai.run.infrastructure.GroqChat
import com.emm.mygame.ai.run.infrastructure.ReceivedRequest
import com.emm.mygame.ai.run.infrastructure.StubReply
import com.emm.mygame.ai.run.infrastructure.VendorStub
import com.emm.mygame.ai.run.infrastructure.completionNaming
import com.emm.mygame.ai.run.infrastructure.groqError
import com.emm.mygame.ai.run.infrastructure.groqFreePlanRow
import com.emm.mygame.ai.run.infrastructure.reply
import com.emm.mygame.ai.run.infrastructure.vendorRestClient
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.net.ServerSocket
import java.net.URI
import java.time.Duration
import java.util.concurrent.CountDownLatch

class GroqVerdictModelTest {
    private val testKey: (String) -> String? = { variable: String ->
        if (variable == "GROQ_API_KEY") "gsk_test_key" else null
    }

    private val completionUsage: TokenUsage = TokenUsage.WithUsage(tokens = 1_026)

    private fun adapterOn(baseUrl: URI, environment: (String) -> String?): GroqVerdictModel = GroqVerdictModel(
        chat = GroqChat(
            client = vendorRestClient(baseUrl, Duration.ofMillis(500)),
            json = JsonMapper.builder().build(),
            environment = environment,
        ),
        json = JsonMapper.builder().build(),
    )

    private fun answerTo(stubReply: StubReply): Pair<Outcome<ModelVerdict>, List<ReceivedRequest>> =
        VendorStub(stubReply).use { stub: VendorStub ->
            val outcome: Outcome<ModelVerdict> =
                adapterOn(stub.baseUrl, testKey).verdictOn(verdictRequest(GPT_OSS_120B), groqFreePlanRow())
            outcome to stub.requests
        }

    @Test
    fun `a 200 whose content matches the schema answers the verdict, the model named, its fingerprint and usage`() {
        val content: String = """{\"verdict\": \"gap_fit\"}"""

        val (outcome: Outcome<ModelVerdict>, _) =
            answerTo(reply(200, GROQ_FREE_PLAN_LIMITS, completionNaming("openai/gpt-oss-120b", content)))

        val expected = ModelVerdict(
            verdict = Verdict.GapFit,
            servedModel = GPT_OSS_120B,
            fingerprint = "fp_2d8e3a71c4",
            usage = TokenUsage.WithUsage(tokens = 1_026),
        )
        assertEquals(Outcome.Success(expected), outcome)
    }

    @Test
    fun `each of the six schema values answers its own verdict`() {
        val wireValues: Map<String, Verdict> = mapOf(
            "ok" to Verdict.Ok,
            "gap_fit" to Verdict.GapFit,
            "card_sense" to Verdict.CardSense,
            "unadmitted_structure" to Verdict.UnadmittedStructure,
            "anchor_frame_copy" to Verdict.AnchorFrameCopy,
            "not_speech" to Verdict.NotSpeech,
        )

        val answered: Map<String, Verdict?> = wireValues.mapValues { (wire: String, _) ->
            val content: String = """{\"verdict\": \"$wire\"}"""
            val (outcome: Outcome<ModelVerdict>, _) =
                answerTo(reply(200, GROQ_FREE_PLAN_LIMITS, completionNaming("openai/gpt-oss-120b", content)))
            (outcome as? Outcome.Success)?.value?.verdict
        }

        assertEquals(wireValues, answered)
    }

    @Test
    fun `a response naming another model than the request's answers a failure naming both`() {
        val content: String = """{\"verdict\": \"ok\"}"""

        val (outcome: Outcome<ModelVerdict>, _) =
            answerTo(reply(200, GROQ_FREE_PLAN_LIMITS, completionNaming("openai/gpt-oss-20b", content)))

        val expected = RunFailure.ServedOtherModel(requested = GPT_OSS_120B, served = ModelId("openai/gpt-oss-20b"))
        assertEquals(Outcome.Failure(expected), outcome)
    }

    @Test
    fun `a verdict outside the schema's enum answers a schema failure with the response's usage`() {
        val content: String = """{\"verdict\": \"maybe\"}"""

        val (outcome: Outcome<ModelVerdict>, _) =
            answerTo(reply(200, GROQ_FREE_PLAN_LIMITS, completionNaming("openai/gpt-oss-120b", content)))

        assertEquals(Outcome.Failure(RunFailure.AnswerOffSchema(GPT_OSS_120B, completionUsage)), outcome)
    }

    @Test
    fun `content with a key the schema does not name answers a schema failure with the response's usage`() {
        val content: String = """{\"verdict\": \"ok\", \"rewrite\": \"Can you give me a hand?\"}"""

        val (outcome: Outcome<ModelVerdict>, _) =
            answerTo(reply(200, GROQ_FREE_PLAN_LIMITS, completionNaming("openai/gpt-oss-120b", content)))

        assertEquals(Outcome.Failure(RunFailure.AnswerOffSchema(GPT_OSS_120B, completionUsage)), outcome)
    }

    @Test
    fun `content that is not JSON answers a schema failure with the response's usage`() {
        val (outcome: Outcome<ModelVerdict>, _) =
            answerTo(reply(200, GROQ_FREE_PLAN_LIMITS, completionNaming("openai/gpt-oss-120b", "ok")))

        assertEquals(Outcome.Failure(RunFailure.AnswerOffSchema(GPT_OSS_120B, completionUsage)), outcome)
    }

    @Test
    fun `a 429 answers a rate limit with the retry-after it names, in seconds`() {
        val headers: Map<String, String> = GROQ_FREE_PLAN_LIMITS + ("retry-after" to "17")

        val (outcome: Outcome<ModelVerdict>, received: List<ReceivedRequest>) =
            answerTo(reply(429, headers, groqError("rate_limit_exceeded")))

        assertEquals(Outcome.Failure(RunFailure.RateLimited(GPT_OSS_120B, Duration.ofSeconds(17))), outcome)
        assertEquals(1, received.size)
    }

    @Test
    fun `a 429 with no retry-after answers a rate limit naming none`() {
        val (outcome: Outcome<ModelVerdict>, _) =
            answerTo(reply(429, GROQ_FREE_PLAN_LIMITS, groqError("rate_limit_exceeded")))

        assertEquals(Outcome.Failure(RunFailure.RateLimited(GPT_OSS_120B, null)), outcome)
    }

    @Test
    fun `error code model_decommissioned answers a gone model`() {
        val (outcome: Outcome<ModelVerdict>, _) =
            answerTo(reply(400, GROQ_FREE_PLAN_LIMITS, groqError("model_decommissioned")))

        assertEquals(Outcome.Failure(RunFailure.ModelGone(GPT_OSS_120B)), outcome)
    }

    @Test
    fun `error code model_not_found answers a gone model`() {
        val (outcome: Outcome<ModelVerdict>, _) =
            answerTo(reply(404, GROQ_FREE_PLAN_LIMITS, groqError("model_not_found")))

        assertEquals(Outcome.Failure(RunFailure.ModelGone(GPT_OSS_120B)), outcome)
    }

    @Test
    fun `a 400 carrying a failed generation is an answer off the schema`() {
        val (outcome: Outcome<ModelVerdict>, _) =
            answerTo(reply(400, GROQ_FREE_PLAN_LIMITS, GROQ_FAILED_GENERATION))

        val refused = RunFailure.AnswerOffSchema(GPT_OSS_120B, TokenUsage.NoUsage, GROQ_REFUSED_GENERATION)
        assertEquals(Outcome.Failure(refused), outcome)
    }

    @Test
    fun `a rejected request keeps its status and error code`() {
        val (unauthorized: Outcome<ModelVerdict>, _) =
            answerTo(reply(401, emptyMap(), groqError("invalid_api_key")))
        val (invalid: Outcome<ModelVerdict>, _) =
            answerTo(reply(400, GROQ_FREE_PLAN_LIMITS, groqError("invalid_request")))
        val (uncoded: Outcome<ModelVerdict>, _) =
            answerTo(reply(400, GROQ_FREE_PLAN_LIMITS, GROQ_ERROR_WITHOUT_CODE))

        assertEquals(Outcome.Failure(RunFailure.RequestRejected(GPT_OSS_120B, 401, "invalid_api_key")), unauthorized)
        assertEquals(Outcome.Failure(RunFailure.RequestRejected(GPT_OSS_120B, 400, "invalid_request")), invalid)
        assertEquals(Outcome.Failure(RunFailure.RequestRejected(GPT_OSS_120B, 400, null)), uncoded)
    }

    @Test
    fun `a 5xx answers an unreachable model after one request, never retried`() {
        val (outcome: Outcome<ModelVerdict>, received: List<ReceivedRequest>) =
            answerTo(reply(503, emptyMap(), """{"error": {"message": "Service Unavailable"}}"""))

        assertEquals(Outcome.Failure(RunFailure.ModelUnreachable(GPT_OSS_120B)), outcome)
        assertEquals(1, received.size)
    }

    @Test
    fun `a refused connection answers an unreachable model`() {
        val closedPort: Int = ServerSocket(0).use { socket: ServerSocket -> socket.localPort }

        val outcome: Outcome<ModelVerdict> =
            adapterOn(URI("http://127.0.0.1:$closedPort"), testKey)
                .verdictOn(verdictRequest(GPT_OSS_120B), groqFreePlanRow())

        assertEquals(Outcome.Failure(RunFailure.ModelUnreachable(GPT_OSS_120B)), outcome)
    }

    @Test
    fun `a read past the timeout answers an unreachable model`() {
        val held = CountDownLatch(1)
        val content: String = """{\"verdict\": \"ok\"}"""
        val heldReply = StubReply(
            status = 200,
            headers = GROQ_FREE_PLAN_LIMITS,
            body = completionNaming("openai/gpt-oss-120b", content),
            heldUntil = held,
        )

        val (outcome: Outcome<ModelVerdict>, received: List<ReceivedRequest>) = answerTo(heldReply)

        assertEquals(Outcome.Failure(RunFailure.ModelUnreachable(GPT_OSS_120B)), outcome)
        assertEquals(1, received.size)
    }

    @Test
    fun `limits stated other than the row's answer stale limits naming both numbers, with the response's usage`() {
        val developerPlan: Map<String, String> =
            mapOf("x-ratelimit-limit-requests" to "500000", "x-ratelimit-limit-tokens" to "250000")
        val content: String = """{\"verdict\": \"ok\"}"""

        val (outcome: Outcome<ModelVerdict>, _) =
            answerTo(reply(200, developerPlan, completionNaming("openai/gpt-oss-120b", content)))

        val expected = RunFailure.StaleLimits(
            model = GPT_OSS_120B,
            tableRequestsPerDay = Limit.Of(1_000),
            statedRequestsPerDay = 500_000,
            tableTokensPerMinute = Limit.Of(8_000),
            statedTokensPerMinute = 250_000,
        )
        assertEquals(Outcome.Failure(expected), outcome)
    }

    @Test
    fun `requests a day stated alone, other than the row's, answer stale limits`() {
        val developerPlanDay: Map<String, String> = mapOf("x-ratelimit-limit-requests" to "500000")
        val content: String = """{\"verdict\": \"ok\"}"""

        val (outcome: Outcome<ModelVerdict>, _) =
            answerTo(reply(200, developerPlanDay, completionNaming("openai/gpt-oss-120b", content)))

        val expected = RunFailure.StaleLimits(
            model = GPT_OSS_120B,
            tableRequestsPerDay = Limit.Of(1_000),
            statedRequestsPerDay = 500_000,
            tableTokensPerMinute = Limit.Of(8_000),
            statedTokensPerMinute = null,
        )
        assertEquals(Outcome.Failure(expected), outcome)
    }

    @Test
    fun `a 429 stating limits other than the row's answers stale limits`() {
        val developerPlan: Map<String, String> = mapOf(
            "x-ratelimit-limit-requests" to "500000",
            "x-ratelimit-limit-tokens" to "250000",
            "retry-after" to "17",
        )

        val (outcome: Outcome<ModelVerdict>, _) = answerTo(reply(429, developerPlan, groqError("rate_limit_exceeded")))

        val expected = RunFailure.StaleLimits(
            model = GPT_OSS_120B,
            tableRequestsPerDay = Limit.Of(1_000),
            statedRequestsPerDay = 500_000,
            tableTokensPerMinute = Limit.Of(8_000),
            statedTokensPerMinute = 250_000,
        )
        assertEquals(Outcome.Failure(expected), outcome)
    }

    @Test
    fun `the request states every parameter, a strict json_schema of the six verdicts, and the key as bearer`() {
        val content: String = """{\"verdict\": \"ok\"}"""

        val (_, received: List<ReceivedRequest>) =
            answerTo(reply(200, GROQ_FREE_PLAN_LIMITS, completionNaming("openai/gpt-oss-120b", content)))

        val request: ReceivedRequest = received.single()
        val body: JsonNode = JsonMapper.builder().build().readTree(request.body)
        val format: JsonNode = body.path("response_format")
        val verdictEnum: List<String> = format.path("json_schema").path("schema").path("properties")
            .path("verdict").path("enum").values().map { value: JsonNode -> value.asString() }
        assertEquals("/openai/v1/chat/completions", request.path)
        assertEquals("Bearer gsk_test_key", request.authorization)
        assertEquals("application/json", request.contentType)
        assertEquals("openai/gpt-oss-120b", body.path("model").asString())
        assertEquals("user", body.path("messages").path(0).path("role").asString())
        assertEquals(verdictRequest(GPT_OSS_120B).prompt, body.path("messages").path(0).path("content").asString())
        assertEquals(400, body.path("max_completion_tokens").asInt())
        assertEquals("low", body.path("reasoning_effort").asString())
        assertEquals(7L, body.path("seed").asLong())
        assertEquals(0.0, body.path("temperature").asDouble())
        assertEquals(1.0, body.path("top_p").asDouble())
        assertEquals("json_schema", format.path("type").asString())
        assertEquals(true, format.path("json_schema").path("strict").asBoolean())
        assertEquals(
            listOf("ok", "gap_fit", "card_sense", "unadmitted_structure", "anchor_frame_copy", "not_speech"),
            verdictEnum,
        )
    }

    @Test
    fun `an unset key answers a failure naming GROQ_API_KEY and sends nothing`() {
        VendorStub(reply(200, GROQ_FREE_PLAN_LIMITS, "{}")).use { stub: VendorStub ->
            val outcome: Outcome<ModelVerdict> =
                adapterOn(stub.baseUrl) { _: String -> null }.verdictOn(verdictRequest(GPT_OSS_120B), groqFreePlanRow())

            assertEquals(Outcome.Failure(RunFailure.KeyMissing("GROQ_API_KEY")), outcome)
            assertEquals(emptyList<ReceivedRequest>(), stub.requests)
        }
    }

    @Test
    fun `an empty key answers a failure naming GROQ_API_KEY and sends nothing`() {
        VendorStub(reply(200, GROQ_FREE_PLAN_LIMITS, "{}")).use { stub: VendorStub ->
            val outcome: Outcome<ModelVerdict> =
                adapterOn(stub.baseUrl) { _: String -> "" }.verdictOn(verdictRequest(GPT_OSS_120B), groqFreePlanRow())

            assertEquals(Outcome.Failure(RunFailure.KeyMissing("GROQ_API_KEY")), outcome)
            assertEquals(emptyList<ReceivedRequest>(), stub.requests)
        }
    }
}
