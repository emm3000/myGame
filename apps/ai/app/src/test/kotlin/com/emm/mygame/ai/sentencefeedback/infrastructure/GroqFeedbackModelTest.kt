package com.emm.mygame.ai.sentencefeedback.infrastructure

import com.emm.mygame.ai.contentreview.domain.ModelParameters
import com.emm.mygame.ai.contentreview.domain.ReasoningEffort
import com.emm.mygame.ai.contentreview.infrastructure.GPT_OSS_120B
import com.emm.mygame.ai.contentreview.infrastructure.GROQ_FREE_PLAN_LIMITS
import com.emm.mygame.ai.contentreview.infrastructure.GroqChat
import com.emm.mygame.ai.contentreview.infrastructure.completionNaming
import com.emm.mygame.ai.contentreview.infrastructure.groqLimitTable
import com.emm.mygame.ai.contentreview.infrastructure.reply
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestEnd
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.infrastructure.ReceivedRequest
import com.emm.mygame.ai.run.infrastructure.VendorStub
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackRequest
import com.emm.mygame.ai.sentencefeedback.domain.ModelFeedback
import com.emm.mygame.ai.sentencefeedback.domain.SentenceFeedback
import com.emm.mygame.ai.vendorRestClient
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.time.Duration

private val json: JsonMapper = JsonMapper.builder().build()

private val request = FeedbackRequest(
    model = GPT_OSS_120B,
    prompt = "Check the sentence.\nSentence:\nThere are several reason.",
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
        val content = """{\"kind\": \"corrected\", \"correction\": \"There are several reasons.\"}"""

        val (answer: Outcome<ModelFeedback>, _) = answerTo(completionNaming("openai/gpt-oss-120b", content))

        val expected = ModelFeedback(
            feedback = SentenceFeedback.Corrected("There are several reasons."),
            servedModel = GPT_OSS_120B,
            usage = RequestEnd.WithUsage(tokens = 1_026),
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
        val naturalWith = """{\"kind\": \"natural\", \"correction\": \"There are several reasons.\"}"""
        val offSchema: Outcome<ModelFeedback> =
            Outcome.Failure(RunFailure.AnswerOffSchema(GPT_OSS_120B, RequestEnd.WithUsage(tokens = 1_026)))

        assertEquals(offSchema, answerTo(completionNaming(GPT_OSS_120B.value, correctedWithout)).first)
        assertEquals(offSchema, answerTo(completionNaming(GPT_OSS_120B.value, naturalWith)).first)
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
    return VendorStub(reply(200, GROQ_FREE_PLAN_LIMITS, withCache)).use { stub: VendorStub ->
        val chat = GroqChat(
            client = vendorRestClient(stub.baseUrl, Duration.ofMillis(500)),
            json = json,
            environment = { variable: String -> if (variable == "GROQ_API_KEY") "gsk_test_key" else null },
            limits = groqLimitTable(),
        )
        GroqFeedbackModel(chat, json).feedbackOn(request) to stub.requests
    }
}
