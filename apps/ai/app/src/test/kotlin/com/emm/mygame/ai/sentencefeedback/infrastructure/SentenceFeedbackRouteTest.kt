package com.emm.mygame.ai.sentencefeedback.infrastructure

import com.emm.mygame.ai.contentreview.infrastructure.GPT_OSS_120B
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestEnd
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.sentencefeedback.domain.SentenceFeedback
import com.sun.net.httpserver.HttpServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

private val json: JsonMapper = JsonMapper.builder().build()
private val roomyCap = RequestsAndTokens(requests = 30, tokens = 45_000)

class SentenceFeedbackRouteTest {
    private val logged = ByteArrayOutputStream()
    private val servers: MutableList<HttpServer> = mutableListOf()

    @AfterEach
    fun stopServers() {
        servers.forEach { server: HttpServer -> server.stop(0) }
    }

    private fun serving(model: ScriptedFeedbackModel, cap: RequestsAndTokens = roomyCap): URI {
        val server: HttpServer = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)
        val route = SentenceFeedbackRoute(
            serving = servedWith(model, cap),
            bearer = ServiceBearer.of(SERVICE_TOKEN),
            json = json,
            log = PrintStream(logged, true),
        )
        server.createContext(SENTENCE_FEEDBACK_PATH, route)
        server.start()
        servers += server
        return URI("http://${server.address.hostString}:${server.address.port}")
    }

    private fun post(
        base: URI,
        body: String,
        authorization: String? = "Bearer $SERVICE_TOKEN",
        path: String = SENTENCE_FEEDBACK_PATH,
    ): HttpResponse<String> {
        val builder: HttpRequest.Builder = HttpRequest.newBuilder(base.resolve(path))
            .timeout(Duration.ofSeconds(5))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body))
        authorization?.let { value: String -> builder.header("Authorization", value) }
        return HttpClient.newHttpClient().send(builder.build(), HttpResponse.BodyHandlers.ofString())
    }

    private fun sentence(text: String): String = json.writeValueAsString(mapOf("sentence" to text))

    private fun failureOf(response: HttpResponse<String>): String =
        json.readTree(response.body()).path("failure").stringValue()

    @Test
    fun `a missing or wrong bearer answers 401 and sends nothing`() {
        val model = ScriptedFeedbackModel(emptyList())
        val base: URI = serving(model)

        val missing: HttpResponse<String> = post(base, sentence("I like coffee."), authorization = null)
        val wrong: HttpResponse<String> =
            post(base, sentence("I like coffee."), authorization = "Bearer 0123456789abcdef0123456789abcdeX")
        val short: HttpResponse<String> = post(base, sentence("I like coffee."), authorization = "Bearer 0123")
        val notBearer: HttpResponse<String> = post(base, sentence("I like coffee."), authorization = SERVICE_TOKEN)

        assertEquals(listOf(401, 401, 401, 401), listOf(missing, wrong, short, notBearer).map { it.statusCode() })
        assertEquals(emptyList<String>(), model.prompts)
    }

    @Test
    fun `a blank or over 200 character sentence answers 422 and sends nothing`() {
        val model = ScriptedFeedbackModel(emptyList())
        val base: URI = serving(model)

        val blank: HttpResponse<String> = post(base, sentence("   "))
        val long: HttpResponse<String> = post(base, sentence("a".repeat(201)))

        assertEquals(listOf(422, 422), listOf(blank.statusCode(), long.statusCode()))
        assertEquals(emptyList<String>(), model.prompts)
    }

    @Test
    fun `an answer is 200 with the kind, the correction, the ids and the three token counts`() {
        val model = ScriptedFeedbackModel(listOf(answeredWith(SentenceFeedback.Corrected("I like coffee."))))
        val base: URI = serving(model)

        val response: HttpResponse<String> = post(base, sentence("I likes coffee."))

        val expected: JsonNode = json.readTree(
            """
            {"kind": "corrected", "correction": "I like coffee.", "modelId": "openai/gpt-oss-120b",
             "promptId": "sentence-feedback-1", "servedModel": "openai/gpt-oss-120b",
             "promptTokens": 250, "cachedTokens": 128, "completionTokens": 50}
            """.trimIndent(),
        )
        assertEquals(200, response.statusCode())
        assertEquals(expected, json.readTree(response.body()))
        assertEquals(listOf("Check:\nI likes coffee."), model.prompts)
    }

    @Test
    fun `natural and unclear answers carry a null correction`() {
        val model = ScriptedFeedbackModel(
            listOf(answeredWith(SentenceFeedback.Natural), answeredWith(SentenceFeedback.Unclear)),
        )
        val base: URI = serving(model)

        val bodies: List<JsonNode> = List(2) { json.readTree(post(base, sentence("I like coffee.")).body()) }

        assertEquals(listOf("natural", "unclear"), bodies.map { body: JsonNode -> body.path("kind").stringValue() })
        assertEquals(listOf(true, true), bodies.map { body: JsonNode -> body.path("correction").isNull })
    }

    @Test
    fun `each failure answers 503 with its member's name and is logged by it`() {
        val failures: List<RunFailure> = listOf(
            RunFailure.KeyMissing("GROQ_API_KEY"),
            RunFailure.RateLimited(GPT_OSS_120B, Duration.ofSeconds(7)),
            RunFailure.ServedOtherModel(GPT_OSS_120B, ModelId("openai/gpt-oss-20b")),
            RunFailure.AnswerOffSchema(GPT_OSS_120B, RequestEnd.WithUsage(tokens = 300)),
            RunFailure.ModelUnreachable(GPT_OSS_120B),
        )
        val model = ScriptedFeedbackModel(failures.map { failure: RunFailure -> Outcome.Failure(failure) })
        val base: URI = serving(model)

        val responses: List<HttpResponse<String>> = failures.map { post(base, sentence("I like coffee.")) }

        val names: List<String> =
            listOf("KeyMissing", "RateLimited", "ServedOtherModel", "AnswerOffSchema", "ModelUnreachable")
        assertEquals(List(5) { 503 }, responses.map { it.statusCode() })
        assertEquals(names, responses.map(::failureOf))
        val logLines: List<String> = logged.toString().lines().dropLast(1)
        assertEquals(names.map { name: String -> "sentence feedback failed: $name" }, logLines)
    }

    @Test
    fun `a request past the cap answers 503 as cap reached and is never sent`() {
        val model = ScriptedFeedbackModel(listOf(answeredWith(SentenceFeedback.Natural)))
        val base: URI = serving(model, cap = RequestsAndTokens(requests = 1, tokens = 45_000))
        post(base, sentence("I like coffee."))

        val refused: HttpResponse<String> = post(base, sentence("I like tea."))

        assertEquals(503, refused.statusCode())
        assertEquals("CapReached", failureOf(refused))
        assertEquals(1, model.prompts.size)
    }

    @Test
    fun `a body without a sentence answers 400 and another path answers 404`() {
        val model = ScriptedFeedbackModel(emptyList())
        val base: URI = serving(model)

        val noSentence: HttpResponse<String> = post(base, """{"text": "I like coffee."}""")
        val notJson: HttpResponse<String> = post(base, "I like coffee.")
        val otherPath: HttpResponse<String> = post(base, sentence("I like coffee."), path = "/sentence-feedback/x")

        assertEquals(listOf(400, 400, 404), listOf(noSentence, notJson, otherPath).map { it.statusCode() })
        assertEquals(emptyList<String>(), model.prompts)
    }
}
