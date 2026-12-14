package com.emm.mygame.core.network.account

import com.emm.mygame.core.model.account.PlayerChromePhase
import com.emm.mygame.core.model.account.PlayerLanguage
import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.account.RestoreResult
import com.emm.mygame.core.model.account.ScaffoldChangeResult
import com.emm.mygame.core.model.account.SessionRepository
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.network.HeldAnswers
import com.emm.mygame.core.network.apiRepositories
import com.emm.mygame.core.network.platform.FakeTokenCipher
import com.emm.mygame.core.network.platform.SessionEnds
import com.emm.mygame.core.network.platform.TokenStore
import com.emm.mygame.core.network.platform.slowMachineEndpoint
import com.emm.mygame.core.testing.TestClock
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PlayerLanguagesTest {

    @get:Rule
    val folder: TemporaryFolder = TemporaryFolder()

    private val api: MockWebServer = MockWebServer()

    private val sessionEnds: SessionEnds = SessionEnds()

    private val store: TokenStore by lazy { TokenStore(File(folder.root, "session"), FakeTokenCipher()) }

    private val named: MutableList<PlayerLanguage> = mutableListOf()

    private val languages: PlayerLanguages by lazy {
        PlayerLanguages(store, onNamed = { language: PlayerLanguage -> named.add(language) })
    }

    @Before
    fun startApi() {
        api.start()
    }

    @After
    fun stopApi() {
        api.close()
    }

    @Test
    fun `holds no language before the api names one`() {
        assertNull(languages.language.value)
    }

    @Test
    fun `holds the spanish scaffold and the scaffold phase a sign-in names`() = runTest {
        api.enqueue(session(code = 200, scaffold = "es", chromePhase = "scaffold", scaffoldVersion = 0))

        sessions().signIn("ines@sotoverde.es", "contrasena")

        assertEquals(PlayerLanguage(PlayerScaffold.Spanish, PlayerChromePhase.Scaffold), languages.language.value)
    }

    @Test
    fun `holds the none scaffold and the english phase a sign-up names`() = runTest {
        api.enqueue(session(code = 201, scaffold = "none", chromePhase = "english", scaffoldVersion = 0))

        sessions().signUp("elena@encinar.es", "contrasena", PlayerScaffold.None)

        assertEquals(PlayerLanguage(PlayerScaffold.None, PlayerChromePhase.English), languages.language.value)
    }

    @Test
    fun `holds the both phase a restored session names`() = runTest {
        store.write("opaque-session")
        api.enqueue(json(200, playerJson(scaffold = "es", chromePhase = "both", scaffoldVersion = 0)))

        sessions().restore()

        assertEquals(PlayerLanguage(PlayerScaffold.Spanish, PlayerChromePhase.Both), languages.language.value)
    }

    @Test
    fun `draws the phase of a learner read over the phase of the sign-in before it`() = runTest {
        api.enqueue(session(code = 200, scaffold = "es", chromePhase = "scaffold", scaffoldVersion = 0))
        api.enqueue(json(200, LEARNER_IN_THE_BOTH_PHASE))

        sessions().signIn("ines@sotoverde.es", "contrasena")
        learner().read()

        assertEquals(PlayerLanguage(PlayerScaffold.Spanish, PlayerChromePhase.Both), languages.language.value)
    }

    @Test
    fun `keeps the phase of a later read when an earlier one answers last`() = runTest {
        api.enqueue(session(code = 200, scaffold = "es", chromePhase = "scaffold", scaffoldVersion = 0))
        sessions().signIn("ines@sotoverde.es", "contrasena")
        api.takeRequest(REQUEST_WAIT_SECONDS, TimeUnit.SECONDS)
        val answers: HeldAnswers = HeldAnswers()
        val restoreAnswer: CountDownLatch =
            answers.holding(
                SESSION_PATH,
                json(200, playerJson(scaffold = "es", chromePhase = "scaffold", scaffoldVersion = 0)),
            )
        answers.answering(LEARNER_PATH, json(200, LEARNER_IN_THE_BOTH_PHASE))
        api.dispatcher = answers

        val restore: Deferred<RestoreResult> = async(start = CoroutineStart.UNDISPATCHED) { sessions().restore() }
        api.takeRequest(REQUEST_WAIT_SECONDS, TimeUnit.SECONDS)
        learner().read()
        restoreAnswer.countDown()
        restore.await()

        assertEquals(PlayerLanguage(PlayerScaffold.Spanish, PlayerChromePhase.Both), languages.language.value)
    }

    @Test
    fun `keeps the scaffold of a held change when a restore sent after it answers first`() = runTest {
        api.enqueue(session(code = 200, scaffold = "es", chromePhase = "scaffold", scaffoldVersion = 0))
        sessions().signIn("ines@sotoverde.es", "contrasena")
        api.takeRequest(REQUEST_WAIT_SECONDS, TimeUnit.SECONDS)
        val answers: HeldAnswers = HeldAnswers()
        val changeAnswer: CountDownLatch = answers.holding(
            SCAFFOLD_PATH,
            json(200, playerJson(scaffold = "none", chromePhase = "english", scaffoldVersion = 1)),
        )
        answers.answering(
            SESSION_PATH,
            json(200, playerJson(scaffold = "es", chromePhase = "scaffold", scaffoldVersion = 0)),
        )
        api.dispatcher = answers

        val change: Deferred<ScaffoldChangeResult> =
            async(start = CoroutineStart.UNDISPATCHED) { sessions().changeScaffold(PlayerScaffold.None) }
        api.takeRequest(REQUEST_WAIT_SECONDS, TimeUnit.SECONDS)
        sessions().restore()
        changeAnswer.countDown()
        change.await()

        assertEquals(PlayerLanguage(PlayerScaffold.None, PlayerChromePhase.English), languages.language.value)
    }

    @Test
    fun `never lets a learner read older than a scaffold change bring the old scaffold back`() = runTest {
        api.enqueue(session(code = 200, scaffold = "es", chromePhase = "scaffold", scaffoldVersion = 0))
        api.enqueue(json(200, playerJson(scaffold = "none", chromePhase = "english", scaffoldVersion = 1)))
        api.enqueue(json(200, learnerRead(scaffold = "es", scaffoldVersion = 0, chromePhase = "scaffold")))

        sessions().signIn("ines@sotoverde.es", "contrasena")
        sessions().changeScaffold(PlayerScaffold.None)
        learner().read()

        assertEquals(PlayerScaffold.None, languages.language.value?.scaffold)
    }

    @Test
    fun `drops the phase of a learner read older than a scaffold change`() = runTest {
        api.enqueue(session(code = 200, scaffold = "es", chromePhase = "scaffold", scaffoldVersion = 0))
        api.enqueue(json(200, playerJson(scaffold = "none", chromePhase = "english", scaffoldVersion = 1)))
        api.enqueue(json(200, learnerRead(scaffold = "es", scaffoldVersion = 0, chromePhase = "both")))

        sessions().signIn("ines@sotoverde.es", "contrasena")
        sessions().changeScaffold(PlayerScaffold.None)
        learner().read()

        assertEquals(PlayerChromePhase.English, languages.language.value?.chromePhase)
    }

    @Test
    fun `drops the phase of a learner read older than a change whose phase the client does not know`() = runTest {
        api.enqueue(session(code = 200, scaffold = "es", chromePhase = "scaffold", scaffoldVersion = 0))
        api.enqueue(json(200, playerJson(scaffold = "none", chromePhase = "latin", scaffoldVersion = 1)))
        api.enqueue(json(200, learnerRead(scaffold = "es", scaffoldVersion = 0, chromePhase = "both")))

        sessions().signIn("ines@sotoverde.es", "contrasena")
        sessions().changeScaffold(PlayerScaffold.None)
        learner().read()

        assertEquals(PlayerChromePhase.Scaffold, languages.language.value?.chromePhase)
    }

    @Test
    fun `holds the scaffold of an answer whose chrome phase the client does not know`() = runTest {
        api.enqueue(session(code = 200, scaffold = "es", chromePhase = "latin", scaffoldVersion = 0))

        sessions().signIn("ines@sotoverde.es", "contrasena")

        assertEquals(PlayerScaffold.Spanish, languages.scaffold.value)
    }

    @Test
    fun `draws the scaffold a learner read names after a change made on another client`() = runTest {
        api.enqueue(session(code = 200, scaffold = "es", chromePhase = "scaffold", scaffoldVersion = 0))
        api.enqueue(json(200, learnerRead(scaffold = "none", scaffoldVersion = 1, chromePhase = "english")))

        sessions().signIn("ines@sotoverde.es", "contrasena")
        learner().read()

        assertEquals(PlayerLanguage(PlayerScaffold.None, PlayerChromePhase.English), languages.language.value)
    }

    @Test
    fun `keeps the phase when a learner read names one the client does not know`() = runTest {
        api.enqueue(session(code = 200, scaffold = "es", chromePhase = "both", scaffoldVersion = 0))
        api.enqueue(json(200, LEARNER_IN_THE_BOTH_PHASE.replace(BOTH_PHASE, "\"chromePhase\":\"latin\"")))

        sessions().signIn("ines@sotoverde.es", "contrasena")
        learner().read()

        assertEquals(PlayerLanguage(PlayerScaffold.Spanish, PlayerChromePhase.Both), languages.language.value)
    }

    @Test
    fun `forgets the language when the player signs out`() = runTest {
        api.enqueue(session(code = 200, scaffold = "es", chromePhase = "both", scaffoldVersion = 0))
        api.enqueue(MockResponse.Builder().code(204).build())

        sessions().signIn("ines@sotoverde.es", "contrasena")
        sessions().signOut()

        assertNull(languages.language.value)
    }

    @Test
    fun `names the same language again when the next session answers it`() = runTest {
        api.enqueue(session(code = 200, scaffold = "es", chromePhase = "scaffold", scaffoldVersion = 0))
        api.enqueue(MockResponse.Builder().code(204).build())
        api.enqueue(session(code = 200, scaffold = "es", chromePhase = "scaffold", scaffoldVersion = 0))
        val spanishScaffold: PlayerLanguage = PlayerLanguage(PlayerScaffold.Spanish, PlayerChromePhase.Scaffold)

        sessions().signIn("ines@sotoverde.es", "contrasena")
        sessions().signOut()
        sessions().signIn("ines@sotoverde.es", "contrasena")

        assertEquals(listOf(spanishScaffold, spanishScaffold), named)
    }

    @Test
    fun `never holds the phase of a read sent before the session ended`() = runTest {
        api.enqueue(session(code = 200, scaffold = "es", chromePhase = "scaffold", scaffoldVersion = 0))
        sessions().signIn("ines@sotoverde.es", "contrasena")
        api.takeRequest(REQUEST_WAIT_SECONDS, TimeUnit.SECONDS)
        val answers: HeldAnswers = HeldAnswers()
        val learnerAnswer: CountDownLatch = answers.holding(LEARNER_PATH, json(200, LEARNER_IN_THE_BOTH_PHASE))
        answers.answering(SIGN_OUT_PATH, MockResponse.Builder().code(204).build())
        api.dispatcher = answers

        val read: Deferred<LearnerReadResult> = async(start = CoroutineStart.UNDISPATCHED) { learner().read() }
        api.takeRequest(REQUEST_WAIT_SECONDS, TimeUnit.SECONDS)
        sessions().signOut()
        learnerAnswer.countDown()
        read.await()

        assertNull(languages.language.value)
    }

    private fun TestScope.sessions(): SessionRepository = apiRepositories(
        endpoint = slowMachineEndpoint(api.url("/api/").toString()),
        tokenStore = store,
        languages = languages,
        sessionEnds = sessionEnds,
    ).sessions

    private fun TestScope.learner(): LearnerRepository = apiRepositories(
        endpoint = slowMachineEndpoint(api.url("/api/").toString()),
        tokenStore = store,
        languages = languages,
        sessionEnds = sessionEnds,
        clock = TestClock(testScheduler, Instant.parse("2026-11-05T10:04:00Z")),
    ).learner

    private fun session(code: Int, scaffold: String, chromePhase: String, scaffoldVersion: Int): MockResponse =
        json(code, """{"token":"opaque-session","player":${playerJson(scaffold, chromePhase, scaffoldVersion)}}""")

    private fun playerJson(scaffold: String, chromePhase: String, scaffoldVersion: Int): String =
        """{"id":"0b6f2f2e-6a43-4a8e-9c4e-2f1d3c4b5a69","email":"ines@sotoverde.es",""" +
            """"emailVerified":true,"scaffold":"$scaffold","scaffoldVersion":$scaffoldVersion,""" +
            """"chromePhase":"$chromePhase"}"""

    private fun learnerRead(scaffold: String, scaffoldVersion: Int, chromePhase: String): String =
        LEARNER_IN_THE_BOTH_PHASE
            .replace(SPANISH_AT_THE_FIRST_VERSION, """"scaffold":"$scaffold","scaffoldVersion":$scaffoldVersion""")
            .replace(BOTH_PHASE, """"chromePhase":"$chromePhase"""")

    private fun json(code: Int, body: String): MockResponse =
        MockResponse.Builder()
            .code(code)
            .addHeader("Content-Type", "application/json")
            .body(body)
            .build()

    private companion object {
        const val REQUEST_WAIT_SECONDS: Long = 5L
        const val SESSION_PATH: String = "/api/auth/session"
        const val LEARNER_PATH: String = "/api/learner"
        const val SIGN_OUT_PATH: String = "/api/auth/sign-out"
        const val SCAFFOLD_PATH: String = "/api/player/scaffold"
        const val SPANISH_AT_THE_FIRST_VERSION: String = """"scaffold":"es","scaffoldVersion":0"""
        const val BOTH_PHASE: String = """"chromePhase":"both""""
        const val LEARNER_IN_THE_BOTH_PHASE: String =
            """{"lessons":[],"texts":[],"hasBandStarted":false,"bandLines":[],"learning":{"retainedWords":null},""" +
                """"stableWordCount":0,"retainedWordCount":0,""" +
                """"nextStep":{"kind":"caughtUp","reason":"lessonsDone","text":null},""" +
                """"chromePhase":"both",$SPANISH_AT_THE_FIRST_VERSION,""" +
                """"nextDueAt":null,"readAt":"2026-11-05T10:05:00.000Z"}"""
    }
}
