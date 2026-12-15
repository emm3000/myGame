package com.emm.mygame.core.network.learning

import com.emm.mygame.core.model.learning.DueReview
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.LearningRepository
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.ReviewAnswerResult
import com.emm.mygame.core.model.learning.ReviewRefusal
import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.model.learning.ReviewsReadResult
import com.emm.mygame.core.model.learning.SentenceComparison
import com.emm.mygame.core.model.learning.SentenceGrade
import com.emm.mygame.core.model.learning.WordId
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
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SentenceRecallRepositoryTest {

    @get:Rule
    val folder: TemporaryFolder = TemporaryFolder()

    private val api: MockWebServer = MockWebServer()

    private val home: WordId = WordId("lesson-1-1")

    @Before
    fun startApi() {
        api.start()
    }

    @After
    fun stopApi() {
        api.close()
    }

    @Test
    fun `reads a due sentence recall that waits for its sentence`() = runTest {
        api.enqueue(json(200, dueSentence(comparison = "null")))

        assertEquals(sentenceRecall(comparison = null), learning().firstDue())
    }

    @Test
    fun `reads a due sentence recall whose comparison waits for its grade`() = runTest {
        api.enqueue(json(200, dueSentence(comparison = "{$COMPARED}")))

        assertEquals(sentenceRecall(comparison = homeComparison), learning().firstDue())
    }

    @Test
    fun `answers the comparison of a different sentence with the marks of the api`() = runTest {
        api.enqueue(json(200, """{"verdict":{"kind":"comparison",$COMPARED}}"""))

        assertEquals(
            ReviewAnswerResult.Answered(ReviewVerdict.Comparison(homeComparison)),
            learning().answer(home, "This is mine home."),
        )
    }

    @Test
    fun `posts the grade the learner chose and nothing else`() = runTest {
        api.enqueue(json(200, CLOSE))
        api.enqueue(json(200, CLOSE))
        val learning: LearningRepository = learning()

        learning.grade(home, SentenceGrade.Close)
        learning.grade(home, SentenceGrade.Missed)

        val close: RecordedRequest = api.takeRequestWithin()
        assertEquals("POST /api/reviews/lesson-1-1/grade", "${close.method} ${close.url.encodedPath}")
        assertEquals("""{"grade":"close"}""", close.body?.utf8())
        assertEquals("""{"grade":"missed"}""", api.takeRequestWithin().body?.utf8())
    }

    @Test
    fun `answers a close verdict`() = runTest {
        api.enqueue(json(200, CLOSE))

        assertEquals(
            ReviewAnswerResult.Answered(
                ReviewVerdict.Close(
                    word = "home",
                    gloss = "casa",
                    dueAt = Instant.parse("2026-12-30T09:00:00.000Z"),
                ),
            ),
            learning().grade(home, SentenceGrade.Close),
        )
    }

    @Test
    fun `answers the sentence refusal the api names`() = runTest {
        val refusals: Map<String, ReviewRefusal> = mapOf(
            "SentenceAwaitingGrade" to ReviewRefusal.SentenceAwaitingGrade,
            "NoSentenceToGrade" to ReviewRefusal.NoSentenceToGrade,
            "FrameNotShown" to ReviewRefusal.FrameNotShown,
        )
        refusals.keys.forEach { kind: String -> api.enqueue(json(409, """{"kind":"$kind"}""")) }

        val graded: List<ReviewAnswerResult> = refusals.keys.map { learning().grade(home, SentenceGrade.Close) }

        assertEquals(refusals.values.map { refusal: ReviewRefusal -> ReviewAnswerResult.Refused(refusal) }, graded)
    }

    @Test
    fun `sends a grade once when the connection drops before the api answers`() = runTest {
        api.enqueue(droppedBeforeTheAnswer())
        api.enqueue(json(200, CLOSE))

        val result: ReviewAnswerResult =
            learning(endpoint = api.twoAddressEndpoint()).grade(home, SentenceGrade.Close)

        assertEquals(ReviewAnswerResult.Unreachable, result)
        assertEquals(1, api.requestCount)
    }

    @Test
    fun `answers unreachable for a grade whose answer is not a verdict`() = runTest {
        api.enqueue(json(200, """{"verdict":1}"""))

        assertEquals(ReviewAnswerResult.Unreachable, learning().grade(home, SentenceGrade.Missed))
    }

    private val homeComparison: SentenceComparison = SentenceComparison(
        word = "home",
        frame = listOf(
            SentenceComparison.FrameSpan(text = "my", isMissed = true),
            SentenceComparison.FrameSpan(text = " home.", isMissed = false),
        ),
        typed = listOf(
            SentenceComparison.TypedSpan(text = "mine", isExtra = true),
            SentenceComparison.TypedSpan(text = " home.", isExtra = false),
        ),
    )

    private fun sentenceRecall(comparison: SentenceComparison?): DueReview.Sentence = DueReview.Sentence(
        wordId = home,
        lesson = LessonId("lesson-1"),
        dueAt = Instant.parse("2026-12-15T09:00:00.000Z"),
        gloss = "casa",
        gappedFrame = listOf(FrameSpan(text = "This is my ____.", support = null)),
        comparison = comparison,
    )

    private suspend fun LearningRepository.firstDue(): DueReview =
        (reviews() as ReviewsReadResult.Read).reviews.due.first()

    private fun TestScope.learning(
        endpoint: ApiEndpoint = slowMachineEndpoint(api.url("/api/").toString()),
    ): LearningRepository = apiRepositories(
        endpoint = endpoint,
        tokenStore = TokenStore(File(folder.root, "session"), FakeTokenCipher()).apply { write("opaque-session") },
        sessionEnds = SessionEnds(),
    ).learning

    private fun dueSentence(comparison: String): String =
        """{"due":[{"mode":"sentence","wordId":"lesson-1-1","lessonId":"lesson-1",""" +
            """"dueAt":"2026-12-15T09:00:00.000Z","gloss":"casa",""" +
            """"gappedFrame":[{"text":"This is my ____.","support":null}],"comparison":$comparison}],""" +
            """"readFirst":[],"nextDueAt":null,"readAt":"2026-12-15T09:30:00.000Z"}"""

    private fun json(code: Int, body: String): MockResponse =
        MockResponse.Builder().code(code).addHeader("Content-Type", "application/json").body(body).build()

    private companion object {
        const val COMPARED: String =
            """"word":"home","frame":[{"text":"my","isMissed":true},{"text":" home.","isMissed":false}],""" +
                """"typed":[{"text":"mine","isExtra":true},{"text":" home.","isExtra":false}]"""
        const val CLOSE: String =
            """{"verdict":{"kind":"close","word":"home","gloss":"casa","dueAt":"2026-12-30T09:00:00.000Z",""" +
                """"stableWordCount":9,"retainedWordCount":0}}"""
    }
}
