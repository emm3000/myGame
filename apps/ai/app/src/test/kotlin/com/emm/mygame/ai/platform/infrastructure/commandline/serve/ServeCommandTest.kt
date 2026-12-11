package com.emm.mygame.ai.platform.infrastructure.commandline.serve

import com.emm.mygame.ai.platform.infrastructure.commandline.EXIT_USAGE
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.infrastructure.PromptReader
import com.emm.mygame.ai.run.infrastructure.groqLimitTable
import com.emm.mygame.ai.sentencefeedback.application.AnswerSentence
import com.emm.mygame.ai.sentencefeedback.application.ServeSentenceFeedback
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackCandidate
import com.emm.mygame.ai.sentencefeedback.domain.SentenceFeedback
import com.emm.mygame.ai.sentencefeedback.infrastructure.FeedbackPromptReader
import com.emm.mygame.ai.sentencefeedback.infrastructure.SERVICE_TOKEN
import com.emm.mygame.ai.sentencefeedback.infrastructure.ScriptedFeedbackModel
import com.emm.mygame.ai.sentencefeedback.infrastructure.SentenceFeedbackServer
import com.emm.mygame.ai.sentencefeedback.infrastructure.answeredWith
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tools.jackson.databind.json.JsonMapper
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

private val servedFlags: List<String> = listOf(
    "--prompt", "sentence-feedback-1",
    "--model", "openai/gpt-oss-120b",
    "--cap-requests", "30",
    "--cap-tokens", "45000",
    "--max-completion-tokens", "512",
    "--reasoning-effort", "low",
    "--seed", "7",
    "--temperature", "0",
    "--top-p", "1",
)

private class HeldLifetime : ServeLifetime {
    val listening: CountDownLatch = CountDownLatch(1)
    val released: CountDownLatch = CountDownLatch(1)
    var server: SentenceFeedbackServer? = null

    override fun serveUntilStopped(server: SentenceFeedbackServer) {
        this.server = server
        listening.countDown()
        released.await()
    }
}

private class Scene(environment: Map<String, String>) {
    val model = ScriptedFeedbackModel(listOf(answeredWith(SentenceFeedback.Natural)))
    val lifetime = HeldLifetime()
    val output = ByteArrayOutputStream()
    val errors = ByteArrayOutputStream()
    val command = ServeCommand(
        prompts = FeedbackPromptReader(PromptReader(ServeCommandTest::class.java.classLoader)),
        admitting = { candidate: FeedbackCandidate, cap: RequestsAndTokens ->
            ServeSentenceFeedback.admitted(candidate, cap, groqLimitTable(), AnswerSentence(model))
        },
        json = JsonMapper.builder().build(),
        environment = environment::get,
        lifetime = lifetime,
        output = PrintStream(output, true),
        errors = PrintStream(errors, true),
    )
}

private val servingEnvironment: Map<String, String> = mapOf("PORT" to "0", "AI_SERVICE_TOKEN" to SERVICE_TOKEN)

private fun withFlag(flag: String, value: String): List<String> =
    servedFlags.chunked(2).flatMap { pair: List<String> -> if (pair[0] == flag) listOf(flag, value) else pair }

class ServeCommandTest {
    @Test
    fun `serve answers POST sentence-feedback on PORT with the committed prompt until it is stopped`() {
        val scene = Scene(servingEnvironment)
        val exit: CompletableFuture<Int> = CompletableFuture.supplyAsync { scene.command.run(servedFlags) }
        assertTrue(scene.lifetime.listening.await(5, TimeUnit.SECONDS))
        val port: Int = scene.lifetime.server?.port ?: error("serve opened no server")
        val request: HttpRequest = HttpRequest.newBuilder(URI("http://127.0.0.1:$port/sentence-feedback"))
            .timeout(Duration.ofSeconds(5))
            .header("Authorization", "Bearer $SERVICE_TOKEN")
            .POST(HttpRequest.BodyPublishers.ofString("""{"sentence": "I like coffee."}"""))
            .build()

        val response: HttpResponse<String> =
            HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString())
        scene.lifetime.released.countDown()

        assertEquals(200, response.statusCode())
        assertEquals(0, exit.get(5, TimeUnit.SECONDS))
        assertTrue(scene.model.prompts.single().endsWith("Sentence:\nI like coffee.\n"))
    }

    @Test
    fun `serve prints what it serves, the cap and the request it measured with 200 one-byte characters`() {
        val scene = Scene(servingEnvironment)
        val exit: CompletableFuture<Int> = CompletableFuture.supplyAsync { scene.command.run(servedFlags) }
        assertTrue(scene.lifetime.listening.await(5, TimeUnit.SECONDS))
        scene.lifetime.released.countDown()
        assertEquals(0, exit.get(5, TimeUnit.SECONDS))

        val printed: String = scene.output.toString()

        assertTrue(printed.contains("serving openai/gpt-oss-120b with the prompt sentence-feedback-1"), printed)
        assertTrue(printed.contains("cap 30 requests and 45000 tokens"), printed)
        assertTrue(printed.contains("a request with 200 one-byte characters: 1368 tokens"), printed)
    }

    @Test
    fun `serve refuses to start when a request with 200 one-byte characters passes 1 500 tokens`() {
        val scene = Scene(servingEnvironment)

        val exit: Int = scene.command.run(withFlag("--max-completion-tokens", "1000"))

        assertEquals(1, exit)
        assertTrue(scene.errors.toString().contains("LongestRequestPastMost(most=1856, bound=1500)"))
        assertEquals(1L, scene.lifetime.listening.count)
    }

    @Test
    fun `serve refuses to start without a service token of at least 32 characters and never prints it`() {
        val missing = Scene(mapOf("PORT" to "0"))
        val short = Scene(mapOf("PORT" to "0", "AI_SERVICE_TOKEN" to "short-token-value"))

        val exits: List<Int> = listOf(missing.command.run(servedFlags), short.command.run(servedFlags))

        assertEquals(listOf(EXIT_USAGE, EXIT_USAGE), exits)
        assertTrue(short.errors.toString().contains("AI_SERVICE_TOKEN"))
        assertFalse(short.errors.toString().contains("short-token-value"))
        assertEquals(listOf(1L, 1L), listOf(missing, short).map { scene: Scene -> scene.lifetime.listening.count })
    }

    @Test
    fun `serve refuses to start without a PORT from 0 to 65535`() {
        val missing = Scene(mapOf("AI_SERVICE_TOKEN" to SERVICE_TOKEN))
        val malformed = Scene(mapOf("PORT" to "eighty", "AI_SERVICE_TOKEN" to SERVICE_TOKEN))
        val past = Scene(mapOf("PORT" to "65536", "AI_SERVICE_TOKEN" to SERVICE_TOKEN))

        val exits: List<Int> = listOf(missing, malformed, past).map { scene: Scene -> scene.command.run(servedFlags) }

        assertEquals(List(3) { EXIT_USAGE }, exits)
        assertTrue(malformed.errors.toString().contains("PORT"))
    }

    @Test
    fun `serve refuses a flag a run takes and serve does not`() {
        val scene = Scene(servingEnvironment)

        val exit: Int = scene.command.run(servedFlags + listOf("--retries", "0"))

        assertEquals(EXIT_USAGE, exit)
        assertTrue(scene.errors.toString().contains("unknown flag --retries"))
    }
}
