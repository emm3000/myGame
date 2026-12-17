package com.emm.mygame.core.network.learning.overview

import com.emm.mygame.core.model.account.PlayerChromePhase
import com.emm.mygame.core.model.account.PlayerLanguage
import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.LessonStartResult
import com.emm.mygame.core.model.learning.overview.ReviewFormatCounts
import com.emm.mygame.core.network.account.PlayerLanguages
import com.emm.mygame.core.network.apiRepositories
import com.emm.mygame.core.network.generated.models.LearnerLesson
import com.emm.mygame.core.network.methodAndPath
import com.emm.mygame.core.network.platform.ApiEndpoint
import com.emm.mygame.core.network.platform.FakeTokenCipher
import com.emm.mygame.core.network.platform.TokenStore
import com.emm.mygame.core.network.platform.droppedBeforeTheAnswer
import com.emm.mygame.core.network.platform.slowMachineEndpoint
import com.emm.mygame.core.network.platform.twoAddressEndpoint
import com.emm.mygame.core.network.takeRequestWithin
import com.emm.mygame.core.testing.reviewsStepOf
import java.io.File
import kotlin.time.Instant
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LearnerRepositoryTest {

    @get:Rule
    val folder: TemporaryFolder = TemporaryFolder()

    private val api: MockWebServer = MockWebServer()

    private val store: TokenStore by lazy {
        TokenStore(File(folder.root, "session"), FakeTokenCipher()).apply { write("opaque-session") }
    }

    private val languages: PlayerLanguages by lazy { PlayerLanguages(store, onNamed = {}) }

    @Before
    fun startApi() {
        api.start()
    }

    @After
    fun stopApi() {
        api.close()
    }

    @Test
    fun `the learner read maps every field of the learner overview`() = runTest {
        api.enqueue(json(200, LEARNER))

        assertEquals(LearnerReadResult.Read(studyingLearner), learner().read())
    }

    @Test
    fun `the learner read names the player's language`() = runTest {
        api.enqueue(json(200, LEARNER))

        learner().read()

        assertEquals(PlayerLanguage(PlayerScaffold.Spanish, PlayerChromePhase.Both), languages.language.value)
    }

    @Test
    fun `answers unreachable for a body that is not a learner`() = runTest {
        api.enqueue(json(200, "[]"))

        assertEquals(LearnerReadResult.Unreachable, learner().read())
    }

    @Test
    fun `reads the learner from GET learner`() = runTest {
        api.enqueue(json(200, LEARNER))

        learner().read()

        assertEquals("GET /api/learner", api.takeRequestWithin().methodAndPath())
    }

    @Test
    fun `reads a reviews step with the lessons to read first beside the lesson that would be next`() = runTest {
        val reviews: String = """{"kind":"reviews","count":4,"formats":{"recognition":2,"recall":1,"sentence":1},""" +
            """"readFirst":["lesson-1"],"lessonId":"lesson-2"}"""
        api.enqueue(json(200, learnerWithNextStep(reviews)))

        val step: LearnerNextStep = LearnerNextStep.Reviews(
            count = 4,
            formats = ReviewFormatCounts(recognition = 2, recall = 1, sentence = 1),
            readFirst = listOf(LessonId("lesson-1")),
            nextLesson = LessonId("lesson-2"),
        )
        assertEquals(step, nextStepRead())
    }

    @Test
    fun `reads a reviews step with no lesson left after it`() = runTest {
        val reviews: String = """{"kind":"reviews","count":4,"formats":{"recognition":0,"recall":3,"sentence":1},""" +
            """"readFirst":[],"lessonId":null}"""
        api.enqueue(json(200, learnerWithNextStep(reviews)))

        val step: LearnerNextStep =
            reviewsStepOf(count = 4, formats = ReviewFormatCounts(recognition = 0, recall = 3, sentence = 1))
        assertEquals(step, nextStepRead())
    }

    @Test
    fun `reads how many of the reviews due are in each format`() = runTest {
        val reviews: String = """{"kind":"reviews","count":24,"formats":{"recognition":3,"recall":13,"sentence":8},""" +
            """"readFirst":[],"lessonId":null}"""
        api.enqueue(json(200, learnerWithNextStep(reviews)))

        assertEquals(
            ReviewFormatCounts(recognition = 3, recall = 13, sentence = 8),
            (nextStepRead() as LearnerNextStep.Reviews).formats,
        )
    }

    @Test
    fun `reads a work lesson on the work topic`() = runTest {
        api.enqueue(json(200, LEARNER.replace(""""topic":"dayToDay"""", """"topic":"work"""")))

        assertEquals(LearnerSnapshot.Topic.Work, learnerRead().lessons.single().topic)
    }

    @Test
    fun `keeps a lesson of the generated client's unknown topic in its place`() = runTest {
        val unknownTopic: String = LearnerLesson.Topic.unknown_default_open_api.value
        api.enqueue(json(200, LEARNER.replace(""""topic":"dayToDay"""", """"topic":"$unknownTopic"""")))

        assertEquals(LessonId("lesson-1") to null, learnerRead().lessons.single().let { it.id to it.topic })
    }

    @Test
    fun `reads a caught-up step with its text`() = runTest {
        api.enqueue(json(200, learnerWithNextStep("""{"kind":"caughtUp","reason":"lessonsDone","text":$TEXT}""")))

        assertEquals(LearnerNextStep.CaughtUp(text = courseTitle), nextStepRead())
    }

    @Test
    fun `reads a learner with no text`() = runTest {
        val noText: String = LEARNER.replace(""""texts":[$TEXT]""", """"texts":[]""")
            .replace(""""text":$TEXT""", """"text":null""")
        val textlessLearner: LearnerSnapshot = studyingLearner.copy(
            texts = emptyList(),
            nextStep = LearnerNextStep.LessonToStudy(LessonId("lesson-2"), text = null),
        )
        api.enqueue(json(200, noText))

        assertEquals(LearnerReadResult.Read(textlessLearner), learner().read())
    }

    @Test
    fun `a start answers the learner read`() = runTest {
        api.enqueue(json(200, LEARNER))

        assertEquals(LessonStartResult.Started(studyingLearner), learner().startLesson(LessonId("lesson-2")))
    }

    @Test
    fun `a start answers LessonNotFound for a lesson the curriculum lacks`() = runTest {
        api.enqueue(MockResponse.Builder().code(404).build())

        assertEquals(LessonStartResult.LessonNotFound, learner().startLesson(LessonId("lesson-99")))
    }

    @Test
    fun `a start answers LessonAlreadyStudied for a lesson whose every word holds a card`() = runTest {
        api.enqueue(json(409, """{"kind":"LessonAlreadyStudied"}"""))

        assertEquals(LessonStartResult.LessonAlreadyStudied, learner().startLesson(LessonId("lesson-1")))
    }

    @Test
    fun `a start posts the lesson to POST lessons`() = runTest {
        api.enqueue(json(200, LEARNER))

        learner().startLesson(LessonId("lesson-2"))

        val start: RecordedRequest = api.takeRequestWithin()
        assertEquals("POST /api/lessons" to """{"lessonId":"lesson-2"}""", start.methodAndPath() to start.body?.utf8())
    }

    @Test
    fun `sends a start once when the connection drops before the api answers`() = runTest {
        api.enqueue(droppedBeforeTheAnswer())
        api.enqueue(json(200, LEARNER))

        val started: LessonStartResult = learner(api.twoAddressEndpoint()).startLesson(LessonId("lesson-2"))

        assertEquals(LessonStartResult.Unreachable to 1, started to api.requestCount)
    }

    private val courseTitle: LearnerSnapshot.TextTitle =
        LearnerSnapshot.TextTitle(TextId("text-1"), "A New Course", fromLesson = LessonId("lesson-1"))

    private val besideCasa: WordSupport = WordSupport(WordSupport.Shown.Beside, "casa", WordSupport.Language.Spanish)

    private val besidePueblo: WordSupport =
        WordSupport(WordSupport.Shown.Beside, "pueblo", WordSupport.Language.Spanish)

    private val studyingLearner: LearnerSnapshot = LearnerSnapshot(
        lessons = listOf(
            LearnerSnapshot.Lesson(
                id = LessonId("lesson-1"),
                theme = "Home",
                topic = LearnerSnapshot.Topic.DayToDay,
                isStudied = true,
                isRetained = true,
                enteringWordCount = 1,
                readings = listOf(
                    LearnerSnapshot.WordReading(
                        id = WordId("lesson-1-1"),
                        word = "home",
                        frame = listOf(
                            KeepGoingSpan(FrameSpan(text = "My ", support = null), isReadWord = false),
                            KeepGoingSpan(FrameSpan(text = "home", support = null), isReadWord = true),
                            KeepGoingSpan(FrameSpan(text = " is in this ", support = null), isReadWord = false),
                            KeepGoingSpan(FrameSpan(text = "town", support = besidePueblo), isReadWord = false),
                            KeepGoingSpan(FrameSpan(text = ".", support = null), isReadWord = false),
                        ),
                        support = besideCasa,
                    ),
                ),
                words = listOf(
                    LearnerSnapshot.Word(WordId("lesson-1-1"), "home", LearnerSnapshot.WordStanding.Recognize),
                    LearnerSnapshot.Word(WordId("lesson-1-2"), word = null, LearnerSnapshot.WordStanding.Retained),
                    LearnerSnapshot.Word(WordId("lesson-1-3"), "food", LearnerSnapshot.WordStanding.NotStarted),
                ),
            ),
        ),
        texts = listOf(courseTitle),
        retainedWords = LearnerSnapshot.RetainedWords(count = 2, total = 5),
        stableWordCount = 4,
        retainedWordCount = 2,
        nextStep = LearnerNextStep.LessonToStudy(LessonId("lesson-2"), text = courseTitle),
        nextDueAt = Instant.parse("2026-11-05T11:00:00Z"),
        readAt = Instant.parse("2026-11-05T10:05:00Z"),
    )

    private suspend fun TestScope.learnerRead(): LearnerSnapshot =
        (learner().read() as LearnerReadResult.Read).learner

    private suspend fun TestScope.nextStepRead(): LearnerNextStep = learnerRead().nextStep

    private fun TestScope.learner(
        endpoint: ApiEndpoint = slowMachineEndpoint(api.url("/api/").toString()),
    ): LearnerRepository = apiRepositories(endpoint = endpoint, tokenStore = store, languages = languages).learner

    private fun learnerWithNextStep(step: String): String = LEARNER.replace(LESSON_TO_STUDY, step)

    private fun json(code: Int, body: String): MockResponse =
        MockResponse.Builder().code(code).addHeader("Content-Type", "application/json").body(body).build()

    private companion object {
        const val TEXT: String = """{"id":"text-1","title":"A New Course","fromLessonId":"lesson-1"}"""
        const val BAND_LINE: String = """{"band":1,"count":3,"total":10}"""
        const val CASA: String = """{"shown":"beside","text":"casa","language":"es"}"""
        const val PUEBLO: String = """{"shown":"beside","text":"pueblo","language":"es"}"""
        const val ESCUELA: String = """{"shown":"beside","text":"escuela","language":"es"}"""
        const val COMIDA: String = """{"shown":"beside","text":"comida","language":"es"}"""
        const val LESSON_TO_STUDY: String = """{"kind":"lessonToStudy","lessonId":"lesson-2","text":$TEXT}"""
        const val LEARNER: String =
            """{"lessons":[{"id":"lesson-1","theme":"Home","topic":"dayToDay",""" +
                """"isStudied":true,"isRetained":true,"words":[""" +
                """{"wordId":"lesson-1-1","word":"home","standing":"recognize","reading":{"word":"home","frame":[""" +
                """{"text":"My ","support":null,"isReadWord":false},""" +
                """{"text":"home","support":null,"isReadWord":true},""" +
                """{"text":" is in this ","support":null,"isReadWord":false},""" +
                """{"text":"town","support":$PUEBLO,"isReadWord":false},""" +
                """{"text":".","support":null,"isReadWord":false}]},"support":$CASA},""" +
                """{"wordId":"lesson-1-2","word":null,"standing":"retained","reading":null,"support":$ESCUELA},""" +
                """{"wordId":"lesson-1-3","word":"food","standing":"notStarted","reading":null,"support":$COMIDA}""" +
                """],"enteringWordCount":1}],""" +
                """"texts":[$TEXT],"bandLines":[$BAND_LINE],""" +
                """"learning":{"retainedWords":{"count":2,"total":5}},""" +
                """"stableWordCount":4,"retainedWordCount":2,"nextStep":$LESSON_TO_STUDY,""" +
                """"chromePhase":"both","scaffold":"es","scaffoldVersion":3,""" +
                """"nextDueAt":"2026-11-05T11:00:00.000Z","readAt":"2026-11-05T10:05:00.000Z"}"""
    }
}
