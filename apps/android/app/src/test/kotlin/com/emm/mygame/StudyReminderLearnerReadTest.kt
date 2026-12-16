package com.emm.mygame

import android.app.AlarmManager
import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.network.account.PlayerLanguages
import com.emm.mygame.core.network.platform.ApiRepositories
import com.emm.mygame.core.network.platform.SessionEnds
import com.emm.mygame.core.network.platform.TokenCipher
import com.emm.mygame.core.network.platform.TokenStore
import com.emm.mygame.core.network.reminder.StudyAnswers
import com.emm.mygame.navigation.AppNavigation
import com.emm.mygame.reminder.StudyReminderAlarm
import com.emm.mygame.reminder.StudyReminderSink
import com.emm.mygame.reminder.StudyReminderStore
import java.time.LocalTime
import java.time.ZoneOffset
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.emptyFlow
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class StudyReminderLearnerReadTest {

    @get:Rule
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val folder: TemporaryFolder = TemporaryFolder()

    private val application: Application = RuntimeEnvironment.getApplication()

    private val morning: Clock = clockAt(Instant.parse("2026-11-17T10:00:00Z"))

    private val api: MockWebServer = MockWebServer()

    private val askedPaths: MutableList<String> = CopyOnWriteArrayList()

    private val scheduled: List<SeenAlarm>
        get() = shadowOf(application.getSystemService(AlarmManager::class.java)).scheduledAlarms.map(::seenAlarmOf)

    @Before
    fun startApiThatReadsTheLearnerAlone() {
        api.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                askedPaths += request.url.encodedPath
                return if (request.url.encodedPath == "/learner") json(200, LESSON_READY) else json(500, "{}")
            }
        }
        api.start()
    }

    @After
    fun stopApi() {
        api.close()
    }

    @Test
    fun `the reminder is set from the learner read with no report read`() {
        showOverAnOlderBuildsReminder(Destination.Today)

        waitForTheReminderOfTheLearnerRead()

        assertEquals(emptyList<String>(), askedPaths.filter { path: String -> path.startsWith("/report") })
    }

    @Test
    fun `opening Me sets the reminder from the learner read`() {
        showOverAnOlderBuildsReminder(Destination.Today, Destination.Settings)

        waitForTheReminderOfTheLearnerRead()
    }

    private fun waitForTheReminderOfTheLearnerRead() {
        composeRule.waitUntil(WAIT_MILLIS) { scheduled == listOf(wakeUpAt("2026-11-17T19:00:00Z")) }
    }

    private fun showOverAnOlderBuildsReminder(vararg destinations: Destination) {
        val repositories: ApiRepositories = repositoriesOver(olderBuildsPreferences())
        val app = FakeAppGraph(
            fakePortBindings(
                clock = morning,
                learner = repositories.learner,
                towns = repositories.towns,
            ),
        )
        composeRule.setContent {
            MyGameTheme {
                KoinIsolatedContext(context = app.graph) {
                    AppNavigation(
                        reminderTaps = emptyFlow(),
                        mailedLinks = emptyFlow(),
                        backStack = rememberNavBackStack(*destinations),
                    )
                }
            }
        }
    }

    private fun olderBuildsPreferences(): SharedPreferences =
        application.getSharedPreferences("study-reminder-older-build-test", Context.MODE_PRIVATE).also {
            it.edit()
                .putBoolean("is_on", true)
                .putInt("time_second_of_day", LocalTime.of(19, 0).toSecondOfDay())
                .putString("cards_waiting_from", "2026-11-20T09:00:00Z")
                .commit()
        }

    private fun repositoriesOver(preferences: SharedPreferences): ApiRepositories {
        val alarm = StudyReminderAlarm(application, morning, zone = { ZoneOffset.UTC })
        val tokens = TokenStore(folder.newFile("session").apply { writeText("opaque-session") }, PlainCipher)
        lateinit var repositories: ApiRepositories
        val sink = StudyReminderSink(
            store = lazyOf(StudyReminderStore(preferences, onChange = alarm::schedule)),
            learner = { repositories.learner },
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
        )
        repositories = ApiRepositories(
            baseUrl = api.url("/").toString(),
            tokenStore = tokens,
            languages = PlayerLanguages(tokens, onNamed = {}),
            sessionEnds = SessionEnds(),
            studyAnswers = StudyAnswers(tokens, sink),
            ioDispatcher = Dispatchers.IO,
            clock = morning,
        )
        return repositories
    }

    private fun json(code: Int, body: String): MockResponse =
        MockResponse.Builder().code(code).addHeader("Content-Type", "application/json").body(body).build()

    private object PlainCipher : TokenCipher {
        override fun encrypt(plain: ByteArray): ByteArray = plain

        override fun decrypt(sealed: ByteArray): ByteArray = sealed
    }

    private companion object {
        const val WAIT_MILLIS: Long = 5_000
        const val LESSON_READY: String =
            """{"lessons":[],"texts":[],"bandLines":[],"learning":{"retainedWords":null},""" +
                """"stableWordCount":0,"retainedWordCount":0,""" +
                """"nextStep":{"kind":"lessonToStudy","lessonId":"lesson-2","text":null},""" +
                """"chromePhase":"both","scaffold":"es","scaffoldVersion":3,""" +
                """"nextDueAt":"2026-11-19T09:00:00.000Z","readAt":"2026-11-17T10:00:00.000Z"}"""
    }
}
