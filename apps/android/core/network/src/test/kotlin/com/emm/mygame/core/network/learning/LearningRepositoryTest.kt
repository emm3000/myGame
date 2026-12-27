package com.emm.mygame.core.network.learning

import com.emm.mygame.core.model.learning.DueReview
import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.LearningRepository
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.ReviewAnswerResult
import com.emm.mygame.core.model.learning.ReviewChoice
import com.emm.mygame.core.model.learning.ReviewHint
import com.emm.mygame.core.model.learning.ReviewHintResult
import com.emm.mygame.core.model.learning.ReviewHintWord
import com.emm.mygame.core.model.learning.ReviewRefusal
import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.model.learning.RetainedLesson
import com.emm.mygame.core.model.learning.ReviewsReadResult
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.placement.ChoiceId
import com.emm.mygame.core.network.apiRepositories
import com.emm.mygame.core.network.platform.ApiEndpoint
import com.emm.mygame.core.network.platform.FakeTokenCipher
import com.emm.mygame.core.network.platform.SessionEnds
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
import mockwebserver3.SocketEffect
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LearningRepositoryTest {

    @get:Rule
    val folder: TemporaryFolder = TemporaryFolder()

    private val api: MockWebServer = MockWebServer()

    private val sessionEnds: SessionEnds = SessionEnds()

    @Before
    fun startApi() {
        api.start()
    }

    @After
    fun stopApi() {
        api.close()
    }

    @Test
    fun `reads the due reviews from the player's reviews`() = runTest {
        api.enqueue(json(200, NO_REVIEWS))

        learning().reviews()

        val request: RecordedRequest = api.takeRequestWithin()
        assertEquals("GET /api/reviews", "${request.method} ${request.url.encodedPath}")
    }

    @Test
    fun `answers the due reviews in the order the api answers them`() = runTest {
        api.enqueue(json(200, TWO_DUE))

        assertEquals(
            ReviewsReadResult.Read(
                DueReviews(
                    due = listOf(
                        DueReview.Recognition(
                            wordId = WordId("lesson-1-2"),
                            lesson = LessonId("lesson-1"),
                            dueAt = Instant.parse("2026-11-10T09:00:00.000Z"),
                            word = "school",
                            frame = listOf(
                                FrameSpan(text = "The kids ", support = null),
                                FrameSpan(
                                    text = "walk",
                                    support = WordSupport(
                                        shown = WordSupport.Shown.Beside,
                                        text = "caminar",
                                        language = WordSupport.Language.Spanish,
                                    ),
                                ),
                                FrameSpan(text = " to school.", support = null),
                            ),
                            choices = listOf(
                                ReviewChoice(id = ChoiceId("0a1b2c3d"), gloss = "escuela"),
                                ReviewChoice(id = ChoiceId("4e5f6a7b"), gloss = "comida"),
                            ),
                        ),
                        DueReview.Recall(
                            wordId = WordId("lesson-1-1"),
                            lesson = LessonId("lesson-1"),
                            dueAt = Instant.parse("2026-11-10T09:01:00.000Z"),
                            gloss = "casa",
                            gappedFrame = listOf(FrameSpan(text = "She goes ___ at six.", support = null)),
                        ),
                    ),
                    readFirst = listOf(LessonId("lesson-1")),
                    nextDueAt = Instant.parse("2026-11-10T09:10:00.000Z"),
                    readAt = Instant.parse("2026-11-10T08:59:30Z"),
                ),
            ),
            learning().reviews(),
        )
    }

    @Test
    fun `reads a support on tap in english`() = runTest {
        api.enqueue(json(200, TWO_DUE.replace(SPANISH_BESIDE, ENGLISH_ON_TAP)))

        val read: ReviewsReadResult = learning().reviews()

        assertEquals(
            WordSupport(
                shown = WordSupport.Shown.OnTap,
                text = "to go on foot",
                language = WordSupport.Language.English,
            ),
            ((read as ReviewsReadResult.Read).reviews.due.first() as DueReview.Recognition).frame[1].support,
        )
    }

    @Test
    fun `draws a span whose support is shown in a way the client does not know as plain text`() = runTest {
        api.enqueue(json(200, TWO_DUE.replace(SPANISH_BESIDE, SPANISH_HIDDEN)))

        val read: ReviewsReadResult = learning().reviews()

        assertEquals(
            FrameSpan(text = "walk", support = null),
            ((read as ReviewsReadResult.Read).reviews.due.first() as DueReview.Recognition).frame[1],
        )
    }

    @Test
    fun `draws a span whose support is in a language the client does not know as plain text`() = runTest {
        api.enqueue(json(200, TWO_DUE.replace(SPANISH_BESIDE, FRENCH_BESIDE)))

        val read: ReviewsReadResult = learning().reviews()

        assertEquals(
            FrameSpan(text = "walk", support = null),
            ((read as ReviewsReadResult.Read).reviews.due.first() as DueReview.Recognition).frame[1],
        )
    }

    @Test
    fun `paces the next review on the server's read instant`() = runTest {
        api.enqueue(json(200, NOTHING_DUE))

        val read: ReviewsReadResult = learning().reviews()

        assertEquals(Instant.parse("2026-11-10T09:04:00.000Z"), (read as ReviewsReadResult.Read).reviews.readAt)
    }

    @Test
    fun `answers unreachable when the reviews cannot reach the api`() = runTest {
        api.close()

        assertEquals(ReviewsReadResult.Unreachable, learning().reviews())
    }

    @Test
    fun `answers unreachable for reviews read at an instant that is not a date`() = runTest {
        api.enqueue(json(200, NOTHING_DUE.replace("2026-11-10T09:04:00.000Z", "soon")))

        assertEquals(ReviewsReadResult.Unreachable, learning().reviews())
    }

    @Test
    fun `answers unreachable for a verdict that is not an object`() = runTest {
        api.enqueue(json(200, answerOf("1")))

        assertEquals(ReviewAnswerResult.Unreachable, learning().answer(WordId("lesson-1-2"), "school"))
    }

    @Test
    fun `posts the hint of the word it names on the player's reviews`() = runTest {
        api.enqueue(json(200, GIVE_UP_HINT_BODY))

        learning().hint(WordId("lesson-1-2"))

        val request: RecordedRequest = api.takeRequestWithin()
        assertEquals("POST /api/reviews/lesson-1-2/hint", "${request.method} ${request.url.encodedPath}")
    }

    @Test
    fun `answers the first letter and the letter count of each word of the hint`() = runTest {
        api.enqueue(json(200, GIVE_UP_HINT_BODY))

        assertEquals(
            ReviewHintResult.Hinted(
                ReviewHint(
                    words = listOf(
                        ReviewHintWord(firstLetter = "g", letterCount = 4),
                        ReviewHintWord(firstLetter = "u", letterCount = 2),
                    ),
                ),
            ),
            learning().hint(WordId("lesson-1-2")),
        )
    }

    @Test
    fun `answers the hint refusal the api names`() = runTest {
        api.enqueue(refused("HintOnRecognition"))

        assertEquals(
            ReviewHintResult.Refused(ReviewRefusal.HintOnRecognition),
            learning().hint(WordId("lesson-1-2")),
        )
    }

    @Test
    fun `sends the answer exactly as typed on the player's reviews`() = runTest {
        api.enqueue(json(200, answerOf(NEAR_MISS)))

        learning().answer(WordId("lesson-1-2"), "  School ")

        val request: RecordedRequest = api.takeRequestWithin()
        assertEquals("POST /api/reviews/lesson-1-2/answer", "${request.method} ${request.url.encodedPath}")
        assertEquals("""{"answer":"  School "}""", request.body?.utf8())
    }

    @Test
    fun `answers a near-miss`() = runTest {
        api.enqueue(json(200, answerOf(NEAR_MISS)))

        val result: ReviewAnswerResult = learning().answer(WordId("lesson-1-2"), "scool")

        assertEquals(ReviewVerdict.NearMiss, (result as ReviewAnswerResult.Answered).verdict)
    }

    @Test
    fun `answers a correct verdict that names no skill and no opened level`() = runTest {
        api.enqueue(json(200, answerOf(CORRECT)))

        val result: ReviewAnswerResult = learning().answer(WordId("lesson-1-2"), "school")

        assertEquals(
            ReviewVerdict.Correct(
                word = "school",
                gloss = "escuela",
                dueAt = Instant.parse("2026-11-12T09:10:00.000Z"),
                retainedLesson = null,
            ),
            (result as ReviewAnswerResult.Answered).verdict,
        )
    }

    @Test
    fun `a correct verdict carries its retained lesson`() = runTest {
        api.enqueue(json(200, answerOf(CORRECT_RETAINING_LESSON)))

        val result: ReviewAnswerResult = learning().answer(WordId("lesson-1-2"), "school")

        assertEquals(
            RetainedLesson(lesson = LessonId("lesson-1"), words = listOf("home", "school")),
            ((result as ReviewAnswerResult.Answered).verdict as ReviewVerdict.Correct).retainedLesson,
        )
    }

    @Test
    fun `a correct verdict carries the frame of its same sentence`() = runTest {
        api.enqueue(json(200, answerOf(CORRECT_SAME_SENTENCE)))

        val result: ReviewAnswerResult = learning().answer(WordId("lesson-1-2"), "we're at school")

        assertEquals(
            "We're at school.",
            ((result as ReviewAnswerResult.Answered).verdict as ReviewVerdict.Correct).frame,
        )
    }

    @Test
    fun `a correct verdict with no frame key is read with no frame`() = runTest {
        api.enqueue(json(200, answerOf(CORRECT)))

        val result: ReviewAnswerResult = learning().answer(WordId("lesson-1-2"), "school")

        assertNull(((result as ReviewAnswerResult.Answered).verdict as ReviewVerdict.Correct).frame)
    }

    @Test
    fun `answers a wrong verdict with the correct form`() = runTest {
        api.enqueue(json(200, answerOf(WRONG)))

        val result: ReviewAnswerResult = learning().answer(WordId("lesson-1-1"), "house")

        assertEquals(
            ReviewVerdict.Wrong(word = "home", gloss = "casa", dueAt = Instant.parse("2026-11-10T09:11:00.000Z")),
            (result as ReviewAnswerResult.Answered).verdict,
        )
    }

    @Test
    fun `a wrong verdict carries the frame its recall showed`() = runTest {
        api.enqueue(json(200, answerOf(WRONG_WITH_ITS_FRAME)))

        val result: ReviewAnswerResult = learning().answer(WordId("lesson-1-1"), "house")

        assertEquals(
            "She goes home at six.",
            ((result as ReviewAnswerResult.Answered).verdict as ReviewVerdict.Wrong).frame,
        )
    }

    @Test
    fun `answers the review refusal the api names`() = runTest {
        val refusals: Map<String, ReviewRefusal> = mapOf(
            "ReviewNotDue" to ReviewRefusal.ReviewNotDue,
            "UnknownChoice" to ReviewRefusal.UnknownChoice,
            "WordNotHeld" to ReviewRefusal.WordNotHeld,
            "UnknownWord" to ReviewRefusal.UnknownWord,
            "QueueFull" to ReviewRefusal.Unrecognized,
        )
        refusals.keys.forEach { kind: String -> api.enqueue(refused(kind)) }

        val answered: List<ReviewAnswerResult> = refusals.keys.map {
            learning().answer(WordId("lesson-1-2"), "school")
        }

        assertEquals(refusals.values.map { refusal: ReviewRefusal -> ReviewAnswerResult.Refused(refusal) }, answered)
    }

    @Test
    fun `sends an answer once when the connection drops before the api answers`() = runTest {
        api.enqueue(droppedBeforeTheAnswer())
        api.enqueue(json(200, answerOf(NEAR_MISS)))
        val learning: LearningRepository = learning(endpoint = api.twoAddressEndpoint())

        val result: ReviewAnswerResult = learning.answer(WordId("lesson-1-2"), "school")

        assertEquals(ReviewAnswerResult.Unreachable, result)
        assertEquals(1, api.requestCount)
    }

    @Test
    fun `answers on a fresh connection after the api closed the idle one`() = runTest {
        api.enqueue(
            MockResponse.Builder()
                .code(200)
                .addHeader("Content-Type", "application/json")
                .body(answerOf(NEAR_MISS))
                .onResponseEnd(SocketEffect.CloseSocket())
                .build(),
        )
        api.enqueue(json(200, answerOf(NEAR_MISS)))
        val learning: LearningRepository = learning()
        learning.answer(WordId("lesson-1-2"), "scool")

        val result: ReviewAnswerResult = learning.answer(WordId("lesson-1-2"), "school")

        assertEquals(ReviewAnswerResult.Answered(ReviewVerdict.NearMiss), result)
    }

    @Test
    fun `answers unreachable when the answer cannot reach the api`() = runTest {
        api.close()

        assertEquals(
            ReviewAnswerResult.Unreachable,
            learning().answer(WordId("lesson-1-2"), "school"),
        )
    }

    private fun TestScope.learning(
        endpoint: ApiEndpoint = slowMachineEndpoint(api.url("/api/").toString()),
    ): LearningRepository {
        val store: TokenStore = signedIn()
        return apiRepositories(
            endpoint = endpoint,
            tokenStore = store,
            sessionEnds = sessionEnds,
        ).learning
    }

    private fun signedIn(): TokenStore =
        TokenStore(File(folder.root, "session"), FakeTokenCipher()).apply { write("opaque-session") }

    private fun answerOf(verdict: String): String = """{"verdict":$verdict}"""

    private fun reviews(body: String): MockResponse = json(200, body)

    private fun refused(kind: String): MockResponse = json(409, """{"kind":"$kind"}""")

    private fun json(code: Int, body: String): MockResponse =
        MockResponse.Builder().code(code).addHeader("Content-Type", "application/json").body(body).build()

    private companion object {
        const val NO_REVIEWS: String =
            """{"due":[],"readFirst":[],"nextDueAt":null,"readAt":"2026-11-10T08:59:30.000Z"}"""
        const val NOTHING_DUE: String =
            """{"due":[],"readFirst":[],"nextDueAt":"2026-11-10T09:10:00.000Z","readAt":"2026-11-10T09:04:00.000Z"}"""
        const val SPANISH_BESIDE: String = """{"shown":"beside","text":"caminar","language":"es"}"""
        const val ENGLISH_ON_TAP: String = """{"shown":"onTap","text":"to go on foot","language":"en"}"""
        const val SPANISH_HIDDEN: String = """{"shown":"hidden","text":"caminar","language":"es"}"""
        const val FRENCH_BESIDE: String = """{"shown":"beside","text":"marcher","language":"fr"}"""
        const val TWO_DUE: String =
            """{"due":[""" +
                """{"mode":"recognition","wordId":"lesson-1-2","lessonId":"lesson-1",""" +
                """"dueAt":"2026-11-10T09:00:00.000Z","word":"school","frame":[{"text":"The kids ","support":null},""" +
                """{"text":"walk","support":$SPANISH_BESIDE},""" +
                """{"text":" to school.","support":null}],""" +
                """"choices":[{"choiceId":"0a1b2c3d","gloss":"escuela"},{"choiceId":"4e5f6a7b","gloss":"comida"}]},""" +
                """{"mode":"recall","wordId":"lesson-1-1","lessonId":"lesson-1",""" +
                """"dueAt":"2026-11-10T09:01:00.000Z","gloss":"casa",""" +
                """"gappedFrame":[{"text":"She goes ___ at six.","support":null}]}""" +
                """],"readFirst":["lesson-1"],"nextDueAt":"2026-11-10T09:10:00.000Z",""" +
                """"readAt":"2026-11-10T08:59:30.000Z"}"""
        const val NEAR_MISS: String = """{"kind":"nearMiss"}"""
        const val CORRECT: String =
            """{"kind":"correct","word":"school","gloss":"escuela","dueAt":"2026-11-12T09:10:00.000Z",""" +
                """"stableWordCount":10,"retainedWordCount":5,"retainedLesson":null}"""
        const val CORRECT_SAME_SENTENCE: String =
            """{"kind":"correct","word":"school","gloss":"escuela","dueAt":"2026-11-14T09:10:00.000Z",""" +
                """"stableWordCount":10,"retainedWordCount":5,"retainedLesson":null,"frame":"We're at school."}"""
        const val CORRECT_RETAINING_LESSON: String =
            """{"kind":"correct","word":"school","gloss":"escuela","dueAt":"2026-11-14T09:10:00.000Z",""" +
                """"stableWordCount":10,"retainedWordCount":5,""" +
                """"retainedLesson":{"lessonId":"lesson-1","words":["home","school"]}}"""
        const val WRONG: String =
            """{"kind":"wrong","word":"home","gloss":"casa","dueAt":"2026-11-10T09:11:00.000Z",""" +
                """"stableWordCount":9,"retainedWordCount":0}"""
        const val WRONG_WITH_ITS_FRAME: String =
            """{"kind":"wrong","word":"home","gloss":"casa","dueAt":"2026-11-10T09:11:00.000Z",""" +
                """"stableWordCount":9,"retainedWordCount":0,"frame":"She goes home at six."}"""
    }
}

private const val GIVE_UP_HINT_BODY: String =
    """{"words":[{"firstLetter":"g","letterCount":4},{"firstLetter":"u","letterCount":2}]}"""
