package com.emm.mygame.core.network.learning.call

import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.call.AnsweredCall
import com.emm.mygame.core.model.learning.call.CallAnswerResult
import com.emm.mygame.core.model.learning.call.CallExchange
import com.emm.mygame.core.model.learning.call.CallId
import com.emm.mygame.core.model.learning.call.CallOfferResult
import com.emm.mygame.core.model.learning.call.CallPhrase
import com.emm.mygame.core.model.learning.call.CallRefusal
import com.emm.mygame.core.model.learning.call.CallReply
import com.emm.mygame.core.model.learning.call.CallReplyResult
import com.emm.mygame.core.model.learning.call.CallRepository
import com.emm.mygame.core.model.learning.call.ReplyFault
import com.emm.mygame.core.network.apiRepositories
import com.emm.mygame.core.network.methodAndPath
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

class CallRepositoryTest {

    @get:Rule
    val folder: TemporaryFolder = TemporaryFolder()

    private val api: MockWebServer = MockWebServer()

    private val answeredId: CallId = CallId("0b6f7f0e-6f0f-4c1e-9a53-3f6a1f1f2a10")

    private val threePhrases: List<CallPhrase> = listOf(
        CallPhrase(WordId("word-128"), text = "find out", meaning = "averiguar"),
        CallPhrase(WordId("word-151"), text = "come up", meaning = "idear"),
        CallPhrase(WordId("word-227"), text = "turn out", meaning = "resultar"),
    )

    private val wirePhrases: String = """[
        {"wordId":"word-128","phrase":"find out","meaning":"averiguar"},
        {"wordId":"word-151","phrase":"come up","meaning":"idear"},
        {"wordId":"word-227","phrase":"turn out","meaning":"resultar"}
    ]"""

    private val secondReply: CallReply = CallReply(
        turn = 2,
        text = "I'll find out.",
        exchanges = listOf(CallExchange(reply = "My car broke down.", line = "Seriously?")),
    )

    private val nextOpening: Instant = Instant.parse("2026-12-28T09:00:00Z")

    private val spentBudget: String =
        """{"kind":"CallBudgetSpent","params":{"nextAt":"2026-12-28T09:00:00.000Z"}}"""

    @Before
    fun startApi() {
        api.start()
    }

    @After
    fun stopApi() {
        api.close()
    }

    @Test
    fun `the offer is read with the stored bearer`() = runTest {
        api.enqueue(json(200, """{"phrases":$wirePhrases}"""))

        calls().readOffer()

        val request: RecordedRequest = api.takeRequestWithin()
        assertEquals(
            listOf("GET /api/calls/offer", "Bearer opaque-session"),
            listOf(request.methodAndPath(), request.headers["Authorization"]),
        )
    }

    @Test
    fun `the offer answers its three phrases, each with its meaning`() = runTest {
        api.enqueue(json(200, """{"phrases":$wirePhrases}"""))

        assertEquals(CallOfferResult.Offered(threePhrases), calls().readOffer())
    }

    @Test
    fun `the offer answers too few phrases`() = runTest {
        api.enqueue(json(409, """{"kind":"NotEnoughCallPhrases"}"""))

        assertEquals(CallOfferResult.Refused(CallRefusal.TooFewPhrases), calls().readOffer())
    }

    @Test
    fun `the offer answers a spent budget with the instant the next call opens`() = runTest {
        api.enqueue(json(429, spentBudget))

        assertEquals(CallOfferResult.Refused(CallRefusal.BudgetSpent(nextOpening)), calls().readOffer())
    }

    @Test
    fun `an offer that never arrives is unreachable`() = runTest {
        val unreached: CallRepository = calls()
        api.close()

        assertEquals(CallOfferResult.Unreachable, unreached.readOffer())
    }

    @Test
    fun `an offer that cannot be read is unreachable`() = runTest {
        api.enqueue(json(200, """{"phrases":"three"}"""))

        assertEquals(CallOfferResult.Unreachable, calls().readOffer())
    }

    @Test
    fun `an offer with no live session is unreachable`() = runTest {
        api.enqueue(MockResponse.Builder().code(401).build())

        assertEquals(CallOfferResult.Unreachable, calls().readOffer())
    }

    @Test
    fun `the offer is sent once when the connection drops before the api answers`() = runTest {
        api.enqueue(droppedBeforeTheAnswer())
        api.enqueue(json(200, """{"phrases":$wirePhrases}"""))

        calls(endpoint = api.twoAddressEndpoint()).readOffer()

        assertEquals(1, api.requestCount)
    }

    @Test
    fun `answering answers the call's id, its phrases and its first line`() = runTest {
        api.enqueue(json(200, """{"callId":"${answeredId.value}","phrases":$wirePhrases,"firstLine":"Finally!"}"""))

        assertEquals(
            CallAnswerResult.Answered(AnsweredCall(answeredId, threePhrases, firstLine = "Finally!")),
            calls().answer(),
        )
        assertEquals("POST /api/calls", api.takeRequestWithin().methodAndPath())
    }

    @Test
    fun `answering answers too few phrases`() = runTest {
        api.enqueue(json(409, """{"kind":"NotEnoughCallPhrases"}"""))

        assertEquals(CallAnswerResult.Refused(CallRefusal.TooFewPhrases), calls().answer())
    }

    @Test
    fun `answering answers a spent budget with the instant the next call opens`() = runTest {
        api.enqueue(json(429, spentBudget))

        assertEquals(CallAnswerResult.Refused(CallRefusal.BudgetSpent(nextOpening)), calls().answer())
    }

    @Test
    fun `answering with no network is unreachable`() = runTest {
        val unreached: CallRepository = calls()
        api.close()

        assertEquals(CallAnswerResult.Unreachable, unreached.answer())
    }

    @Test
    fun `answering is sent once when the connection drops before the api answers`() = runTest {
        api.enqueue(droppedBeforeTheAnswer())
        api.enqueue(json(200, """{"callId":"${answeredId.value}","phrases":$wirePhrases,"firstLine":"Finally!"}"""))

        calls(endpoint = api.twoAddressEndpoint()).answer()

        assertEquals(1, api.requestCount)
    }

    @Test
    fun `a reply sends its turn, its text and every exchange before it`() = runTest {
        api.enqueue(json(200, """{"line":"And then?","saidWordIds":[],"isLast":false}"""))

        calls().send(answeredId, secondReply)

        val request: RecordedRequest = api.takeRequestWithin()
        assertEquals(
            listOf(
                "POST /api/calls/${answeredId.value}/replies",
                """{"turn":2,"reply":"I'll find out.",""" +
                    """"exchanges":[{"reply":"My car broke down.","line":"Seriously?"}]}""",
            ),
            listOf(request.methodAndPath(), request.body?.utf8()),
        )
    }

    @Test
    fun `a reply answers the caller's line, the phrases said and whether it is the last`() = runTest {
        api.enqueue(json(200, """{"line":"Fine. Bye.","saidWordIds":["word-128"],"isLast":true}"""))

        assertEquals(
            CallReplyResult.LineArrived("Fine. Bye.", saidWords = listOf(WordId("word-128")), isLast = true),
            calls().send(answeredId, secondReply),
        )
    }

    @Test
    fun `a reply whose line failed answers the resends left and the phrases said`() = runTest {
        api.enqueue(
            json(503, """{"kind":"CallUnavailable","params":{"resendsLeft":1,"saidWordIds":["word-128"]}}"""),
        )

        assertEquals(
            CallReplyResult.LineFailed(resendsLeft = 1, saidWords = listOf(WordId("word-128"))),
            calls().send(answeredId, secondReply),
        )
    }

    @Test
    fun `a refused reply answers its fault`() = runTest {
        val faults: Map<String, ReplyFault> = mapOf(
            "blank" to ReplyFault.Blank,
            "tooLong" to ReplyFault.TooLong,
            "noLetter" to ReplyFault.NoLetter,
            "notLatin" to ReplyFault.NotLatin,
            "outOfTurn" to ReplyFault.OutOfTurn,
        )
        val replying: CallRepository = calls()

        val answered: List<CallReplyResult> = faults.keys.map { fault: String ->
            api.enqueue(json(422, """{"kind":"ReplyRefused","params":{"fault":"$fault"}}"""))
            replying.send(answeredId, secondReply)
        }

        assertEquals(faults.values.map(CallReplyResult::Refused), answered)
    }

    @Test
    fun `a first reply answers a spent budget with the instant the next call opens`() = runTest {
        api.enqueue(json(429, spentBudget))

        assertEquals(CallReplyResult.BudgetSpent(nextOpening), calls().send(answeredId, secondReply))
    }

    @Test
    fun `a reply to a call that ended answers that it is over`() = runTest {
        api.enqueue(json(409, """{"kind":"CallOver"}"""))

        assertEquals(CallReplyResult.CallOver, calls().send(answeredId, secondReply))
    }

    @Test
    fun `a reply to a call the api does not hold answers that it is unknown`() = runTest {
        api.enqueue(json(404, """{"kind":"UnknownCall"}"""))

        assertEquals(CallReplyResult.UnknownCall, calls().send(answeredId, secondReply))
    }

    @Test
    fun `a reply with an answer the phone cannot read is unreachable`() = runTest {
        api.enqueue(MockResponse.Builder().code(400).build())
        api.enqueue(json(422, """{"kind":"ReplyRefused","params":{"fault":"tooKind"}}"""))
        val replying: CallRepository = calls()

        assertEquals(
            List(2) { CallReplyResult.Unreachable },
            List(2) { replying.send(answeredId, secondReply) },
        )
    }

    @Test
    fun `a reply is sent once when the connection drops before the api answers`() = runTest {
        api.enqueue(droppedBeforeTheAnswer())
        api.enqueue(json(200, """{"line":"And then?","saidWordIds":[],"isLast":false}"""))

        val answered: CallReplyResult =
            calls(endpoint = api.twoAddressEndpoint()).send(answeredId, secondReply)

        assertEquals(CallReplyResult.Unreachable to 1, answered to api.requestCount)
    }

    @Test
    fun `a call waits at most 30 seconds for the api`() = runTest {
        val builders: MutableList<OkHttpClient.Builder> = mutableListOf()
        val recorded = ApiEndpoint(baseUrl = api.url("/api/").toString()) { OkHttpClient.Builder().also(builders::add) }

        calls(endpoint = recorded)

        assertEquals(
            listOf(Triple(30_000, 0, 0)),
            builders.map { builder: OkHttpClient.Builder ->
                val client: OkHttpClient = builder.build()
                Triple(client.callTimeoutMillis, client.readTimeoutMillis, client.writeTimeoutMillis)
            },
        )
    }

    private fun TestScope.calls(
        endpoint: ApiEndpoint = slowMachineEndpoint(api.url("/api/").toString()),
    ): CallRepository = apiRepositories(endpoint = endpoint, tokenStore = signedIn()).calls

    private fun signedIn(): TokenStore =
        TokenStore(File(folder.root, "session"), FakeTokenCipher()).apply { write("opaque-session") }

    private fun json(code: Int, body: String): MockResponse =
        MockResponse.Builder().code(code).addHeader("Content-Type", "application/json").body(body).build()
}
