package com.emm.mygame.ai.sentencefeedback.infrastructure

import com.emm.mygame.ai.run.domain.ModelParameters
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.ReasoningEffort
import com.emm.mygame.ai.run.domain.TokenUsage
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.infrastructure.GPT_OSS_120B
import com.emm.mygame.ai.run.infrastructure.GROQ_FAILED_GENERATION
import com.emm.mygame.ai.run.infrastructure.GROQ_REFUSED_GENERATION
import com.emm.mygame.ai.run.infrastructure.GROQ_FREE_PLAN_LIMITS
import com.emm.mygame.ai.run.infrastructure.GroqChat
import com.emm.mygame.ai.run.infrastructure.ReceivedRequest
import com.emm.mygame.ai.run.infrastructure.StubReply
import com.emm.mygame.ai.run.infrastructure.VendorStub
import com.emm.mygame.ai.run.infrastructure.completionNaming
import com.emm.mygame.ai.run.infrastructure.groqFreePlanRow
import com.emm.mygame.ai.run.infrastructure.reply
import com.emm.mygame.ai.run.infrastructure.vendorRestClient
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackRequest
import com.emm.mygame.ai.sentencefeedback.domain.ModelFeedback
import com.emm.mygame.ai.sentencefeedback.domain.SentenceFeedback
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.time.Duration

private val json: JsonMapper = JsonMapper.builder().build()

private val request = FeedbackRequest(
    model = GPT_OSS_120B,
    prompt = "Check the sentence.\nSentence:\nI need two ticket.",
    parameters = ModelParameters(
        maxCompletionTokens = 512,
        reasoningEffort = ReasoningEffort.Low,
        seed = 7,
        temperature = 0.0,
        topP = 1.0,
    ),
)

class GroqFeedbackModelTest {
    @Test
    fun `a corrected answer names its correction, the model served, the usage and the cached tokens`() {
        val content = """{\"kind\": \"corrected\", \"correction\": \"I need two tickets.\"}"""

        val (answer: Outcome<ModelFeedback>, _) = answerTo(completionNaming("openai/gpt-oss-120b", content))

        val expected = ModelFeedback(
            feedback = SentenceFeedback.Corrected("I need two tickets."),
            servedModel = GPT_OSS_120B,
            usage = TokenUsage.WithUsage(tokens = 1_026),
            promptTokens = 812,
            cachedTokens = 512,
            completionTokens = 214,
        )
        assertEquals(Outcome.Success(expected), answer)
    }

    @Test
    fun `natural and unclear answers carry no correction`() {
        val natural = """{\"kind\": \"natural\", \"correction\": null}"""
        val unclear = """{\"kind\": \"unclear\", \"correction\": null}"""

        assertEquals(SentenceFeedback.Natural, feedbackOf(answerTo(completionNaming(GPT_OSS_120B.value, natural))))
        assertEquals(SentenceFeedback.Unclear, feedbackOf(answerTo(completionNaming(GPT_OSS_120B.value, unclear))))
    }

    @Test
    fun `a correction missing from a corrected answer, or given with a natural one, is off the schema`() {
        val correctedWithout = """{\"kind\": \"corrected\", \"correction\": null}"""
        val naturalWith = """{\"kind\": \"natural\", \"correction\": \"I need two tickets.\"}"""
        val offSchema: Outcome<ModelFeedback> =
            Outcome.Failure(RunFailure.AnswerOffSchema(GPT_OSS_120B, TokenUsage.WithUsage(tokens = 1_026)))

        assertEquals(offSchema, answerTo(completionNaming(GPT_OSS_120B.value, correctedWithout)).first)
        assertEquals(offSchema, answerTo(completionNaming(GPT_OSS_120B.value, naturalWith)).first)
    }

    @Test
    fun `a 400 carrying a failed generation is an answer off the schema`() {
        val (answer: Outcome<ModelFeedback>, _) = answerTo(reply(400, GROQ_FREE_PLAN_LIMITS, GROQ_FAILED_GENERATION))

        val refused = RunFailure.AnswerOffSchema(GPT_OSS_120B, TokenUsage.NoUsage, GROQ_REFUSED_GENERATION)
        assertEquals(Outcome.Failure(refused), answer)
    }

    @Test
    fun `the request sends the prompt and a strict schema of the kind and the correction`() {
        val natural = """{\"kind\": \"natural\", \"correction\": null}"""

        val (_, received: List<ReceivedRequest>) = answerTo(completionNaming(GPT_OSS_120B.value, natural))

        val body: JsonNode = json.readTree(received.single().body)
        val schema: JsonNode = body.path("response_format").path("json_schema")
        assertEquals(request.prompt, body.path("messages").path(0).path("content").stringValue())
        assertEquals("sentence_feedback", schema.path("name").stringValue())
        assertEquals(true, schema.path("strict").booleanValue())
        assertEquals(
            "[\"natural\",\"corrected\",\"unclear\"]",
            schema.path("schema").path("properties").path("kind").path("enum").toString(),
        )
        assertEquals(512, body.path("max_completion_tokens").intValue())
        assertEquals("low", body.path("reasoning_effort").stringValue())
    }
}

private fun feedbackOf(answer: Pair<Outcome<ModelFeedback>, List<ReceivedRequest>>): SentenceFeedback =
    (answer.first as Outcome.Success).value.feedback

private fun answerTo(completion: String): Pair<Outcome<ModelFeedback>, List<ReceivedRequest>> {
    val withCache: String = completion.replace(
        "\"completion_tokens_details\"",
        "\"prompt_tokens_details\": { \"cached_tokens\": 512 },\n    \"completion_tokens_details\"",
    )
    return answerTo(reply(200, GROQ_FREE_PLAN_LIMITS, withCache))
}

private fun answerTo(stubReply: StubReply): Pair<Outcome<ModelFeedback>, List<ReceivedRequest>> =
    VendorStub(stubReply).use { stub: VendorStub ->
        val chat = GroqChat(
            client = vendorRestClient(stub.baseUrl, Duration.ofMillis(500)),
            json = json,
            environment = { variable: String -> if (variable == "GROQ_API_KEY") "gsk_test_key" else null },
        )
        GroqFeedbackModel(chat, json).feedbackOn(request, groqFreePlanRow()) to stub.requests
    }
