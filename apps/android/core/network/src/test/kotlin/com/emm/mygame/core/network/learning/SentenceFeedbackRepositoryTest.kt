package com.emm.mygame.core.network.learning

import com.emm.mygame.core.model.learning.OwnSentenceFault
import com.emm.mygame.core.model.learning.SentenceFeedbackRepository
import com.emm.mygame.core.model.learning.SentenceFeedbackResult
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.network.apiRepositories
import com.emm.mygame.core.network.platform.ApiEndpoint
import com.emm.mygame.core.network.platform.FakeTokenCipher
import com.emm.mygame.core.network.platform.TokenStore
import com.emm.mygame.core.network.platform.droppedBeforeTheAnswer
import com.emm.mygame.core.network.platform.slowMachineEndpoint
import com.emm.mygame.core.network.platform.twoAddressEndpoint
import com.emm.mygame.core.network.takeRequestWithin
import java.io.File
import kotlin.time.Instant
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SentenceFeedbackRepositoryTest {

    @get:Rule
    val folder: TemporaryFolder = TemporaryFolder()

    private val api: MockWebServer = MockWebServer()

    private val homeWord: WordId = WordId("lesson-1-1")

    @Before
    fun startApi() {
        api.start()
    }

    @After
    fun stopApi() {
        api.close()
    }

    @Test
    fun `posts the word and the sentence with the stored bearer`() = runTest {
        api.enqueue(json(200, """{"kind":"natural"}"""))

        feedback().check(homeWord, "I go home.")

        val request: RecordedRequest = api.takeRequestWithin()
        assertEquals(
            listOf(
                "POST /api/sentence-feedback",
                "Bearer opaque-session",
                """{"wordId":"lesson-1-1","sentence":"I go home."}""",
            ),
            listOf(
                "${request.method} ${request.url.encodedPath}",
                request.headers["Authorization"],
                request.body?.utf8(),
            ),
        )
    }

    @Test
    fun `answers natural`() = runTest {
        api.enqueue(json(200, """{"kind":"natural"}"""))

        assertEquals(SentenceFeedbackResult.Natural, feedback().check(homeWord, "I go home."))
    }

    @Test
    fun `answers corrected when the api sends a correction`() = runTest {
        api.enqueue(json(200, """{"kind":"corrected","correction":"I go home."}"""))

        assertEquals(SentenceFeedbackResult.Corrected, feedback().check(homeWord, "I goes home."))
    }

    @Test
    fun `answers corrected when the api sends no correction`() = runTest {
        api.enqueue(json(200, """{"kind":"corrected"}"""))

        assertEquals(SentenceFeedbackResult.Corrected, feedback().check(homeWord, "I goes home."))
    }

    @Test
    fun `answers unclear`() = runTest {
        api.enqueue(json(200, """{"kind":"unclear"}"""))

        assertEquals(SentenceFeedbackResult.Unclear, feedback().check(homeWord, "home go the"))
    }

    @Test
    fun `answers unavailable when the api names the check unavailable`() = runTest {
        api.enqueue(json(503, """{"kind":"SentenceFeedbackUnavailable"}"""))

        assertEquals(SentenceFeedbackResult.Unavailable, feedback().check(homeWord, "I go home."))
    }

    @Test
    fun `answers a spent budget with the instant the next check opens`() = runTest {
        api.enqueue(json(429, """{"kind":"FeedbackBudgetSpent","params":{"nextAt":"2026-12-09T18:30:00.000Z"}}"""))

        assertEquals(
            SentenceFeedbackResult.BudgetSpent(Instant.parse("2026-12-09T18:30:00Z")),
            feedback().check(homeWord, "I go home."),
        )
    }

    @Test
    fun `answers a refused sentence with its fault`() = runTest {
        api.enqueue(json(422, """{"kind":"OwnSentenceRefused","params":{"fault":"notLatin"}}"""))

        assertEquals(
            SentenceFeedbackResult.Refused(OwnSentenceFault.NotLatin),
            feedback().check(homeWord, "Я иду домой."),
        )
    }

    @Test
    fun `answers unavailable when the api cannot be reached`() = runTest {
        val sentences: SentenceFeedbackRepository = feedback()
        api.close()

        assertEquals(SentenceFeedbackResult.Unavailable, sentences.check(homeWord, "I go home."))
    }

    @Test
    fun `sends a sentence once when the connection drops before the api answers`() = runTest {
        api.enqueue(droppedBeforeTheAnswer())
        api.enqueue(json(200, """{"kind":"natural"}"""))

        feedback(endpoint = api.twoAddressEndpoint()).check(homeWord, "I go home.")

        assertEquals(1, api.requestCount)
    }

    @Test
    fun `waits at most 30 seconds for the api on a check`() = runTest {
        val builders: BuilderRecord = BuilderRecord(api.url("/api/").toString())

        apiRepositories(endpoint = builders.endpoint, tokenStore = signedIn()).sentenceFeedback

        assertEquals(listOf(30_000), builders.callTimeoutsMillis())
    }

    @Test
    fun `reads and writes for as long as the 30 second check may last`() = runTest {
        val builders: BuilderRecord = BuilderRecord(api.url("/api/").toString())

        apiRepositories(endpoint = builders.endpoint, tokenStore = signedIn()).sentenceFeedback

        assertEquals(listOf(0 to 0), builders.readAndWriteTimeoutsMillis())
    }

    @Test
    fun `keeps no call timeout on the other signed-in calls`() = runTest {
        val builders: BuilderRecord = BuilderRecord(api.url("/api/").toString())

        apiRepositories(endpoint = builders.endpoint, tokenStore = signedIn()).learning

        assertEquals(listOf(0, 0), builders.callTimeoutsMillis())
    }

    private fun TestScope.feedback(
        endpoint: ApiEndpoint = slowMachineEndpoint(api.url("/api/").toString()),
    ): SentenceFeedbackRepository = apiRepositories(endpoint = endpoint, tokenStore = signedIn()).sentenceFeedback

    private fun signedIn(): TokenStore =
        TokenStore(File(folder.root, "session"), FakeTokenCipher()).apply { write("opaque-session") }

    private fun json(code: Int, body: String): MockResponse =
        MockResponse.Builder().code(code).addHeader("Content-Type", "application/json").body(body).build()
}

private class BuilderRecord(baseUrl: String) {

    private val builders: MutableList<OkHttpClient.Builder> = mutableListOf()

    val endpoint: ApiEndpoint = ApiEndpoint(baseUrl = baseUrl) { OkHttpClient.Builder().also(builders::add) }

    fun callTimeoutsMillis(): List<Int> =
        builders.map { builder: OkHttpClient.Builder -> builder.build().callTimeoutMillis }

    fun readAndWriteTimeoutsMillis(): List<Pair<Int, Int>> =
        builders.map { builder: OkHttpClient.Builder ->
            val client: OkHttpClient = builder.build()
            client.readTimeoutMillis to client.writeTimeoutMillis
        }
}
