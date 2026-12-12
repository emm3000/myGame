package com.emm.mygame.core.network.reminder

import com.emm.mygame.core.model.holdout.HoldoutCheckRepository
import com.emm.mygame.core.model.holdout.HoldoutCheckWeek
import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.LearningRepository
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.ReviewsReadResult
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.LessonStartResult
import com.emm.mygame.core.model.placement.PlacementBand
import com.emm.mygame.core.model.report.ReportReadResult
import com.emm.mygame.core.model.report.ReportRepository
import com.emm.mygame.core.model.report.TownReport
import com.emm.mygame.core.model.town.TownRepository
import com.emm.mygame.core.network.HeldAnswers
import com.emm.mygame.core.network.apiRepositories
import com.emm.mygame.core.network.platform.FakeTokenCipher
import com.emm.mygame.core.network.platform.TokenStore
import com.emm.mygame.core.network.platform.slowMachineEndpoint
import com.emm.mygame.core.network.takeRequestWithin
import com.emm.mygame.core.testing.FakeStudyAnswerSink
import com.emm.mygame.core.testing.StudyAnswer
import com.emm.mygame.core.testing.TestClock
import java.io.File
import java.util.concurrent.CountDownLatch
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
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class StudyAnswersTest {

    @get:Rule
    val folder: TemporaryFolder = TemporaryFolder()

    private val api: MockWebServer = MockWebServer()

    private val sink: FakeStudyAnswerSink = FakeStudyAnswerSink()

    private val store: TokenStore by lazy {
        TokenStore(File(folder.root, "session"), FakeTokenCipher()).apply { write("opaque-session") }
    }

    private var answers: StudyAnswers? = null

    @Before
    fun startApi() {
        api.start()
    }

    @After
    fun stopApi() {
        api.close()
    }

    @Test
    fun `every learner answer reaches the reminder`() = runTest {
        repeat(2) { api.enqueue(json(200, LEARNER)) }
        val repository: LearnerRepository = learner()

        val answered: List<LearnerSnapshot?> = listOf(
            (repository.read() as? LearnerReadResult.Read)?.learner,
            (repository.startLesson(LessonId("lesson-1")) as? LessonStartResult.Started)?.learner,
        )

        assertEquals(answered.map { read: LearnerSnapshot? -> read?.let(::freshLearner) }, sink.answers)
    }

    @Test
    fun `a town's running lesson never reaches the reminder`() = runTest {
        api.enqueue(json(200, TOWN.replace(NO_LESSON_SLOT, RUNNING_LESSON)))

        town().read()

        assertEquals(emptyList<StudyAnswer>(), sink.answers)
    }

    @Test
    fun `a town's due holdout check never reaches the reminder`() = runTest {
        api.enqueue(json(200, TOWN.replace(NO_DUE_CHECK, ONE_DUE_CHECK)))

        town().read()

        assertEquals(emptyList<StudyAnswer>(), sink.answers)
    }

    @Test
    fun `a holdout checks answer never reaches the reminder`() = runTest {
        repeat(2) { api.enqueue(json(200, checks(DUE_CHECK))) }

        holdoutChecks().read()
        holdoutChecks().skip(PlacementBand.Second, HoldoutCheckWeek.Eighth)

        assertEquals(emptyList<StudyAnswer>(), sink.answers)
    }

    @Test
    fun `a reviews answer reaches the reminder`() = runTest {
        api.enqueue(json(200, NOTHING_DUE))

        val read: DueReviews = (learning().reviews() as ReviewsReadResult.Read).reviews

        assertEquals(listOf(StudyAnswer.Reviews(read)), sink.answers)
    }

    @Test
    fun `a Report answer reaches the study answer sink`() = runTest {
        api.enqueue(json(200, REPORT))

        val read: TownReport = (reports().read() as ReportReadResult.Read).report

        assertEquals(listOf(StudyAnswer.Report(read)), sink.answers)
    }

    @Test
    fun `a refusal or an outage feeds nothing`() = runTest {
        api.enqueue(json(500, "{}"))
        api.enqueue(json(503, "{}"))
        api.enqueue(json(500, "{}"))
        api.enqueue(json(409, """{"kind":"LessonAlreadyStudied"}"""))

        learning().reviews()
        reports().read()
        learner().read()
        learner().startLesson(LessonId("lesson-1"))
        api.close()
        learner().read()

        assertEquals(emptyList<StudyAnswer>(), sink.answers)
    }

    @Test
    fun `a session change reaches the reminder`() = runTest {
        town()

        store.write("next-session")

        assertEquals(listOf(StudyAnswer.SessionChanged), sink.answers)
    }

    @Test
    fun `drops an answer whose read started before the session changed`() = runTest {
        val held: HeldAnswers = HeldAnswers()
        val reviewsAnswer: CountDownLatch = held.holding(REVIEWS_PATH, json(200, NOTHING_DUE))
        api.dispatcher = held
        val learning: LearningRepository = learning()

        val read: Deferred<ReviewsReadResult> = async(start = CoroutineStart.UNDISPATCHED) { learning.reviews() }
        api.takeRequestWithin()
        store.write("next-session")
        reviewsAnswer.countDown()
        read.await()

        assertEquals(listOf(StudyAnswer.SessionChanged), sink.answers)
    }

    @Test
    fun `a learner answer older than the last reviews answer leaves the cards to it`() = runTest {
        val held: HeldAnswers = HeldAnswers()
        val learnerAnswer: CountDownLatch = held.holding(LEARNER_PATH, json(200, LEARNER))
        held.answering(REVIEWS_PATH, json(200, NOTHING_DUE))
        api.dispatcher = held
        val repository: LearnerRepository = learner()

        val staleRead: Deferred<LearnerReadResult> = async(start = CoroutineStart.UNDISPATCHED) { repository.read() }
        api.takeRequestWithin()
        val reviews: DueReviews = (learning().reviews() as ReviewsReadResult.Read).reviews
        learnerAnswer.countDown()
        val answered: LearnerSnapshot = (staleRead.await() as LearnerReadResult.Read).learner

        assertEquals(
            listOf(StudyAnswer.Reviews(reviews), StudyAnswer.Learner(answered, areCardsFresh = false)),
            sink.answers,
        )
    }

    @Test
    fun `drops a reviews answer older than the last learner answer`() = runTest {
        val held: HeldAnswers = HeldAnswers()
        val reviewsAnswer: CountDownLatch = held.holding(REVIEWS_PATH, json(200, NOTHING_DUE))
        held.answering(LEARNER_PATH, json(200, LEARNER))
        api.dispatcher = held
        val learning: LearningRepository = learning()

        val staleRead: Deferred<ReviewsReadResult> = async(start = CoroutineStart.UNDISPATCHED) { learning.reviews() }
        api.takeRequestWithin()
        val answered: LearnerSnapshot = (learner().read() as LearnerReadResult.Read).learner
        reviewsAnswer.countDown()
        staleRead.await()

        assertEquals(listOf(freshLearner(answered)), sink.answers)
    }

    @Test
    fun `drops a Report answer older than the last learner answer`() = runTest {
        val held: HeldAnswers = HeldAnswers()
        val reportAnswer: CountDownLatch = held.holding(REPORT_PATH, json(200, REPORT))
        held.answering(LEARNER_PATH, json(200, LEARNER))
        api.dispatcher = held
        val reports: ReportRepository = reports()

        val staleRead: Deferred<ReportReadResult> = async(start = CoroutineStart.UNDISPATCHED) { reports.read() }
        api.takeRequestWithin()
        val answered: LearnerSnapshot = (learner().read() as LearnerReadResult.Read).learner
        reportAnswer.countDown()
        staleRead.await()

        assertEquals(listOf(freshLearner(answered)), sink.answers)
    }

    @Test
    fun `keeps a reviews answer sent after a learner read that answered first`() = runTest {
        val held: HeldAnswers = HeldAnswers()
        val learnerAnswer: CountDownLatch = held.holding(LEARNER_PATH, json(200, LEARNER))
        val reviewsAnswer: CountDownLatch = held.holding(REVIEWS_PATH, json(200, NOTHING_DUE))
        api.dispatcher = held
        val repository: LearnerRepository = learner()
        val learning: LearningRepository = learning()

        val learnerRead: Deferred<LearnerReadResult> = async(start = CoroutineStart.UNDISPATCHED) { repository.read() }
        api.takeRequestWithin()
        val reviewsRead: Deferred<ReviewsReadResult> =
            async(start = CoroutineStart.UNDISPATCHED) { learning.reviews() }
        api.takeRequestWithin()
        learnerAnswer.countDown()
        val answered: LearnerSnapshot = (learnerRead.await() as LearnerReadResult.Read).learner
        reviewsAnswer.countDown()
        val reviews: DueReviews = (reviewsRead.await() as ReviewsReadResult.Read).reviews

        assertEquals(listOf(freshLearner(answered), StudyAnswer.Reviews(reviews)), sink.answers)
    }

    @Test
    fun `drops a learner answer older than the last learner answer`() = runTest {
        val held: HeldAnswers = HeldAnswers()
        val readAnswer: CountDownLatch = held.holding(LEARNER_PATH, json(200, LEARNER))
        held.answering(LESSONS_PATH, json(200, LEARNER))
        api.dispatcher = held
        val repository: LearnerRepository = learner()

        val staleRead: Deferred<LearnerReadResult> = async(start = CoroutineStart.UNDISPATCHED) { repository.read() }
        api.takeRequestWithin()
        val started: LearnerSnapshot =
            (repository.startLesson(LessonId("lesson-1")) as LessonStartResult.Started).learner
        readAnswer.countDown()
        staleRead.await()

        assertEquals(listOf(freshLearner(started)), sink.answers)
    }

    private fun freshLearner(learner: LearnerSnapshot): StudyAnswer =
        StudyAnswer.Learner(learner, areCardsFresh = true)

    private fun studyAnswers(): StudyAnswers =
        answers ?: StudyAnswers(store, sink).also { created: StudyAnswers -> answers = created }

    private fun TestScope.town(): TownRepository = apiRepositories(
        endpoint = slowMachineEndpoint(api.url("/api/").toString()),
        tokenStore = store,
        studyAnswers = studyAnswers(),
        clock = TestClock(testScheduler, Instant.parse("2026-11-05T10:00:00Z")),
    ).towns

    private fun TestScope.learner(): LearnerRepository = apiRepositories(
        endpoint = slowMachineEndpoint(api.url("/api/").toString()),
        tokenStore = store,
        studyAnswers = studyAnswers(),
    ).learner

    private fun TestScope.learning(): LearningRepository = apiRepositories(
        endpoint = slowMachineEndpoint(api.url("/api/").toString()),
        tokenStore = store,
        studyAnswers = studyAnswers(),
    ).learning

    private fun TestScope.reports(): ReportRepository = apiRepositories(
        endpoint = slowMachineEndpoint(api.url("/api/").toString()),
        tokenStore = store,
        studyAnswers = studyAnswers(),
    ).reports

    private fun TestScope.holdoutChecks(): HoldoutCheckRepository = apiRepositories(
        endpoint = slowMachineEndpoint(api.url("/api/").toString()),
        tokenStore = store,
        studyAnswers = studyAnswers(),
    ).holdoutChecks

    private fun json(code: Int, body: String): MockResponse =
        MockResponse.Builder().code(code).addHeader("Content-Type", "application/json").body(body).build()

    private fun checks(vararg states: String): String = """{"checks":[${states.joinToString(",")}]}"""

    private companion object {
        const val LEARNER_PATH: String = "/api/learner"
        const val LESSONS_PATH: String = "/api/lessons"
        const val REVIEWS_PATH: String = "/api/reviews"
        const val REPORT_PATH: String = "/api/report"
        const val DUE_CHECK: String = """{"kind":"due","band":1,"week":8}"""
        const val NO_DUE_CHECK: String = """"dueHoldoutChecks":[]"""
        const val ONE_DUE_CHECK: String = """"dueHoldoutChecks":[{"band":1,"week":8}]"""
        const val NO_LESSON_SLOT: String = """"lessonSlot":null"""
        const val RUNNING_LESSON: String =
            """"lessonSlot":{"lessonId":"lesson-1","startedAt":"2026-11-05T10:00:00.000Z",""" +
                """"finishesAt":"2026-11-05T10:20:00.000Z"}"""
        const val LEARNER: String =
            """{"lessons":[],"texts":[],"hasBandStarted":true,"bandLines":[],"learning":{"retainedWords":null},""" +
                """"stableWordCount":0,"retainedWordCount":0,""" +
                """"nextStep":{"kind":"lessonToStudy","lessonId":"lesson-2","text":null},""" +
                """"chromePhase":"both","scaffold":"es","scaffoldVersion":3,""" +
                """"nextDueAt":"2026-11-07T08:00:00.000Z","readAt":"2026-11-05T10:05:00.000Z"}"""
        const val NOTHING_DUE: String =
            """{"due":[],"readFirst":[],"nextDueAt":"2026-11-10T09:10:00.000Z","readAt":"2026-11-10T09:04:00.000Z"}"""
        const val REPORT: String =
            """{"dueCount":0,"due":[],"readFirst":[],"nextDueAt":"2026-11-07T08:00:00.000Z",""" +
                """"readAt":"2026-11-07T07:00:00.000Z","news":[]}"""
        const val STOCK: String = """{"amount":120,"ratePerHour":30.5,"capacity":1000,"fullAt":null}"""
        const val FLAT: String = """{"level":1,"nextLevel":null}"""
        const val HIRING: String =
            """{"order":null,"hires":{"worker":0,"truck":0},"terms":{""" +
                """"worker":{"cost":{"money":40,"food":0,"power":0,"material":0},"secondsPerHire":60,""" +
                """"people":1,"requiredOfficeLevel":1},""" +
                """"truck":{"cost":{"money":80,"food":40,"power":40,"material":60},"secondsPerHire":180,""" +
                """"people":1,"requiredOfficeLevel":3}}}"""
        const val TOWN: String =
            """{"name":"Riverton","label":"town","site":{"region":1,"area":1,"site":1},"terrain":"fields",""" +
                """"season":null,"stocks":{"money":$STOCK,"food":$STOCK,"power":$STOCK,"material":$STOCK},""" +
                """"people":{"supplied":10,"free":4,"atWork":6},""" +
                """"buildings":{"homes":$FLAT,"farm":$FLAT,"factory":$FLAT,"powerStation":$FLAT,""" +
                """"storage":$FLAT,"school":$FLAT,"office":$FLAT},""" +
                """"work":{"slot":null,"waitingList":[],"cap":2},""" +
                """"hiring":$HIRING,"job":null,""" +
                """"lessons":[],"releasedLessons":[],"texts":[],"dueHoldoutChecks":[],""" +
                """"hasBandStarted":false,"bandLines":[],"skills":[],"lessonSlot":null,""" +
                """"learning":{"cap":10,"inLearning":0,"retainedWords":null,"nextInLearningDueAt":null},""" +
                """"stableWordCount":0,"retainedWordCount":0,""" +
                """"nextStep":{"kind":"caughtUp","reason":"lessonsDone","goal":null,"text":null},"tip":null,""" +
                """"chromePhase":"scaffold","scaffold":"es","scaffoldVersion":0,"nextDueAt":null,"away":null,""" +
                """"readAt":"2026-11-05T10:05:00.000Z"}"""
    }
}
