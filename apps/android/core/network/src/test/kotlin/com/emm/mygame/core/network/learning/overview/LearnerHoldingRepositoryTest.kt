package com.emm.mygame.core.network.learning.overview

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.LessonStartResult
import com.emm.mygame.core.network.HeldAnswers
import com.emm.mygame.core.network.apiRepositories
import com.emm.mygame.core.network.platform.FakeTokenCipher
import com.emm.mygame.core.network.platform.TokenStore
import com.emm.mygame.core.network.platform.slowMachineEndpoint
import com.emm.mygame.core.network.takeRequestWithin
import java.io.File
import java.util.concurrent.CountDownLatch
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LearnerHoldingRepositoryTest {

    @get:Rule
    val folder: TemporaryFolder = TemporaryFolder()

    private val api: MockWebServer = MockWebServer()

    private val store: TokenStore by lazy {
        TokenStore(File(folder.root, "session"), FakeTokenCipher()).apply { write("opaque-session") }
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
    fun `holds the learner the last read answered`() = runTest {
        api.enqueue(json(200, learnerRetaining(count = 3)))
        val repository: LearnerRepository = repository()

        repository.read()

        assertEquals(threeOfFive, repository.learner.value?.retainedWords)
    }

    @Test
    fun `holds the learner a lesson's start answers`() = runTest {
        api.enqueue(json(200, learnerRetaining(count = 3)))
        val repository: LearnerRepository = repository()

        repository.startLesson(LessonId("lesson-1"))

        assertEquals(threeOfFive, repository.learner.value?.retainedWords)
    }

    @Test
    fun `keeps the held learner through a failed read`() = runTest {
        api.enqueue(json(200, learnerRetaining(count = 3)))
        api.enqueue(json(500, "{}"))
        val repository: LearnerRepository = repository()
        repository.read()

        repository.read()

        assertEquals(threeOfFive, repository.learner.value?.retainedWords)
    }

    @Test
    fun `holds no learner once the session changes`() = runTest {
        api.enqueue(json(200, learnerRetaining(count = 3)))
        val repository: LearnerRepository = repository()
        repository.read()

        store.write("next-session")

        assertEquals(null, repository.learner.value)
    }

    @Test
    fun `never holds a read that answers after the session changed`() = runTest {
        val held = HeldAnswers()
        val staleAnswer: CountDownLatch = held.holding(LEARNER_PATH, json(200, learnerRetaining(count = 3)))
        api.dispatcher = held
        val repository: LearnerRepository = repository()

        val staleRead: Deferred<LearnerReadResult> =
            async(start = CoroutineStart.UNDISPATCHED) { repository.read() }
        api.takeRequestWithin()
        store.write("next-session")
        staleAnswer.countDown()
        staleRead.await()

        assertEquals(null, repository.learner.value)
    }

    @Test
    fun `never holds a read sent before the start that answered first`() = runTest {
        val held = HeldAnswers()
        val staleAnswer: CountDownLatch = held.holding(LEARNER_PATH, json(200, learnerRetaining(count = 1)))
        held.answering(LESSONS_PATH, json(200, learnerRetaining(count = 3)))
        api.dispatcher = held
        val repository: LearnerRepository = repository()

        val staleRead: Deferred<LearnerReadResult> =
            async(start = CoroutineStart.UNDISPATCHED) { repository.read() }
        api.takeRequestWithin()
        val started: LessonStartResult = repository.startLesson(LessonId("lesson-1"))
        staleAnswer.countDown()
        staleRead.await()

        assertEquals((started as LessonStartResult.Started).learner, repository.learner.value)
    }

    private val threeOfFive: LearnerSnapshot.RetainedWords = LearnerSnapshot.RetainedWords(count = 3, total = 5)

    private fun TestScope.repository(): LearnerRepository =
        apiRepositories(endpoint = slowMachineEndpoint(api.url("/api/").toString()), tokenStore = store).learner

    private fun json(code: Int, body: String): MockResponse =
        MockResponse.Builder().code(code).addHeader("Content-Type", "application/json").body(body).build()

    private fun learnerRetaining(count: Int): String =
        """{"lessons":[],"texts":[],"hasBandStarted":true,"bandLines":[],""" +
            """"learning":{"retainedWords":{"count":$count,"total":5}},"stableWordCount":0,"retainedWordCount":0,""" +
            """"nextStep":{"kind":"caughtUp","reason":"lessonsDone","text":null},""" +
            """"chromePhase":"both","scaffold":"es","scaffoldVersion":3,"nextDueAt":null,""" +
            """"readAt":"2026-11-05T10:05:00.000Z"}"""

    private companion object {
        const val LEARNER_PATH: String = "/api/learner"
        const val LESSONS_PATH: String = "/api/lessons"
    }
}
