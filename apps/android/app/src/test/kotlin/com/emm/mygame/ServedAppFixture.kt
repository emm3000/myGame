package com.emm.mygame

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.reminder.StudyAnswerSink
import com.emm.mygame.core.network.account.PlayerLanguages
import com.emm.mygame.core.network.platform.ApiRepositories
import com.emm.mygame.core.network.platform.SessionEnds
import com.emm.mygame.core.network.platform.TokenCipher
import com.emm.mygame.core.network.platform.TokenStore
import com.emm.mygame.core.network.reminder.StudyAnswers
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.navigation.AppNavigation
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.emptyFlow
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RuntimeEnvironment

abstract class ServedAppFixture {

    @get:Rule
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val folder: TemporaryFolder = TemporaryFolder()

    protected val application: Application = RuntimeEnvironment.getApplication()

    protected val morning: Clock = clockAt(Instant.parse("2026-11-17T10:00:00Z"))

    private val api: MockWebServer = MockWebServer()

    protected val askedPaths: MutableList<String> = CopyOnWriteArrayList()

    protected val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)

    protected val session: File by lazy { File(folder.root, "session") }

    protected open val cipher: TokenCipher = PlainCipher

    private val sessionEnds: SessionEnds = SessionEnds()

    private var backStack: NavBackStack<NavKey>? = null

    protected abstract val answers: Map<String, String>

    protected open val slowPaths: Set<String> = emptySet()

    @Before
    fun startApi() {
        api.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                askedPaths += request.url.encodedPath
                val answer: String? = answers[request.url.encodedPath]
                val response: MockResponse = if (answer == null) json(500, "{}") else json(200, answer)
                if (request.url.encodedPath !in slowPaths) return response
                return response.newBuilder().headersDelay(1, TimeUnit.SECONDS).build()
            }
        }
        api.start()
    }

    @After
    fun stopApi() {
        api.close()
    }

    protected fun showing(repositories: ApiRepositories, vararg destinations: Destination) {
        val app = FakeAppGraph(
            fakePortBindings(
                clock = morning,
                sessionEnds = sessionEnds,
                sessions = repositories.sessions,
                learner = repositories.learner,
                learning = repositories.learning,
                recorder = recorder,
            ),
        )
        composeRule.setContent {
            MyGameTheme {
                KoinIsolatedContext(context = app.graph) {
                    AppNavigation(
                        reminderTaps = emptyFlow(),
                        mailedLinks = emptyFlow(),
                        backStack = rememberNavBackStack(*destinations)
                            .also { stack: NavBackStack<NavKey> -> backStack = stack },
                    )
                }
            }
        }
    }

    protected fun shownStack(): List<NavKey> = composeRule.runOnIdle { checkNotNull(backStack).toList() }

    protected fun repositoriesOver(sink: StudyAnswerSink): ApiRepositories {
        val tokens = TokenStore(session.apply { writeText("opaque-session") }, cipher)
        return ApiRepositories(
            baseUrl = api.url("/").toString(),
            tokenStore = tokens,
            languages = PlayerLanguages(tokens, onNamed = {}),
            sessionEnds = sessionEnds,
            studyAnswers = StudyAnswers(tokens, sink),
            ioDispatcher = Dispatchers.IO,
        )
    }

    private fun json(code: Int, body: String): MockResponse =
        MockResponse.Builder().code(code).addHeader("Content-Type", "application/json").body(body).build()

    private object PlainCipher : TokenCipher {
        override fun encrypt(plain: ByteArray): ByteArray = plain

        override fun decrypt(sealed: ByteArray): ByteArray = sealed

        override fun replaceKey(): Unit = Unit
    }

    protected companion object {
        const val WAIT_MILLIS: Long = 5_000
        const val LESSON_READY: String =
            """{"lessons":[],"texts":[],"bandLines":[],"learning":{"retainedWords":null},""" +
                """"stableWordCount":0,"retainedWordCount":0,""" +
                """"nextStep":{"kind":"lessonToStudy","lessonId":"lesson-2","text":null},""" +
                """"chromePhase":"both","scaffold":"es","scaffoldVersion":3,""" +
                """"nextDueAt":"2026-11-19T09:00:00.000Z","readAt":"2026-11-17T10:00:00.000Z"}"""
    }
}
