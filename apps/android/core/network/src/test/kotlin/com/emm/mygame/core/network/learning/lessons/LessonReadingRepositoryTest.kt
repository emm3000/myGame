package com.emm.mygame.core.network.learning.lessons

import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.lessons.LessonReading
import com.emm.mygame.core.model.learning.lessons.LessonReadingRepository
import com.emm.mygame.core.model.learning.lessons.LessonReadingResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.network.SignedInRepositoryFixture
import com.emm.mygame.core.network.apiRepositories
import com.emm.mygame.core.network.methodAndPath
import com.emm.mygame.core.network.platform.slowMachineEndpoint
import com.emm.mygame.core.network.takeRequestWithin
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import org.junit.Assert.assertEquals
import org.junit.Test

class LessonReadingRepositoryTest : SignedInRepositoryFixture() {

    @Test
    fun `reads a lesson's words with their frames, and how many are kept`() = runTest {
        api.enqueue(json(200, HOME_READING))

        assertEquals(LessonReadingResult.Read(homeReading), lessons().readLesson(firstLesson))
    }

    @Test
    fun `reads a lesson whose every word is kept`() = runTest {
        api.enqueue(json(200, """{"lessonId":"lesson-1","words":[],"keptCount":5}"""))

        assertEquals(
            LessonReadingResult.Read(LessonReading(words = emptyList(), keptCount = 5)),
            lessons().readLesson(firstLesson),
        )
    }

    @Test
    fun `asks for the lesson by its id`() = runTest {
        api.enqueue(json(200, HOME_READING))

        lessons().readLesson(firstLesson)

        assertEquals("GET /api/lessons/lesson-1", api.takeRequestWithin().methodAndPath())
    }

    @Test
    fun `answers not found for a lesson the curriculum lacks`() = runTest {
        api.enqueue(MockResponse.Builder().code(404).build())

        assertEquals(LessonReadingResult.LessonNotFound, lessons().readLesson(LessonId("lesson-900")))
    }

    @Test
    fun `answers unreachable when the lesson read fails`() = runTest {
        api.enqueue(MockResponse.Builder().code(500).build())

        assertEquals(LessonReadingResult.Unreachable, lessons().readLesson(firstLesson))
    }

    @Test
    fun `answers unreachable for a body that is not a lesson's reading`() = runTest {
        api.enqueue(json(200, """{"lessonId":"lesson-1"}"""))

        assertEquals(LessonReadingResult.Unreachable, lessons().readLesson(firstLesson))
    }

    private val firstLesson: LessonId = LessonId("lesson-1")

    private val homeReading: LessonReading = LessonReading(
        words = listOf(
            LearnerSnapshot.WordReading(
                id = WordId("lesson-1-1"),
                word = "home",
                frame = listOf(
                    KeepGoingSpan(span = FrameSpan(text = "This is my ", support = null), isReadWord = false),
                    KeepGoingSpan(span = FrameSpan(text = "home", support = null), isReadWord = true),
                    KeepGoingSpan(span = FrameSpan(text = ".", support = null), isReadWord = false),
                ),
                support = WordSupport(WordSupport.Shown.OnTap, "hogar", WordSupport.Language.Spanish),
            ),
        ),
        keptCount = 4,
    )

    private fun TestScope.lessons(): LessonReadingRepository = apiRepositories(
        endpoint = slowMachineEndpoint(api.url("/api/").toString()),
        tokenStore = signedIn(),
    ).lessonReadings

    private companion object {
        const val HOME_READING: String =
            """{"lessonId":"lesson-1","words":[{"wordId":"lesson-1-1","word":"home",""" +
                """"support":{"shown":"onTap","text":"hogar","language":"es"},"frame":[""" +
                """{"text":"This is my ","support":null,"isReadWord":false},""" +
                """{"text":"home","support":null,"isReadWord":true},""" +
                """{"text":".","support":null,"isReadWord":false}]}],"keptCount":4}"""
    }
}
