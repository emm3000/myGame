package com.emm.mygame.core.network.town.school

import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.placement.PlacementBand
import com.emm.mygame.core.model.town.TownReadResult
import com.emm.mygame.core.model.town.TownResourceKind
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.model.town.school.TownLessonRefusal
import com.emm.mygame.core.model.town.school.TownLessonResult
import com.emm.mygame.core.model.town.school.WordStanding
import com.emm.mygame.core.network.takeRequestWithin
import com.emm.mygame.core.network.town.TownRepositoryFixture
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.RecordedRequest
import org.junit.Assert.assertEquals
import org.junit.Test

class TownLessonsRepositoryTest : TownRepositoryFixture() {

    private val firstLesson: LessonId = LessonId("lesson-1")

    @Test
    fun `reads each lesson with its terms and its word count`() = runTest {
        api.enqueue(json(200, LESSON_TOWN))

        val read: TownSnapshot = (town().read() as TownReadResult.Read).town

        assertEquals(
            listOf(
                TownSnapshot.Lesson(
                    id = firstLesson,
                    theme = "A day in town",
                    duration = 150.seconds,
                    requiredSchoolLevel = 2,
                    skill = TownSnapshot.LessonSkill(TownResourceKind.Food, ratePercent = 5),
                    isStudied = true,
                    wordCount = 2,
                    enteringWordCount = 1,
                    readings = listOf(
                        TownSnapshot.WordReading(
                            id = WordId("word-1"),
                            word = "home",
                            frame = listOf(FrameSpan(text = "This is my home.", support = null)),
                            support = WordSupport(
                                shown = WordSupport.Shown.Beside,
                                text = "hogar",
                                language = WordSupport.Language.Spanish,
                            ),
                        ),
                    ),
                    standings = listOf(WordStanding.Recognize, WordStanding.Retained),
                ),
            ),
            read.lessons,
        )
    }

    @Test
    fun `reads the words a lesson enters into learning apart from its word count`() = runTest {
        api.enqueue(json(200, LESSON_TOWN))

        val read: TownSnapshot = (town().read() as TownReadResult.Read).town

        assertEquals(1, read.lessons.single().enteringWordCount)
    }

    @Test
    fun `reads the words a released lesson enters into learning apart from its word count`() = runTest {
        api.enqueue(json(200, LESSON_TOWN.replace(""""releasedLessons":[]""", """"releasedLessons":[$RELEASED]""")))

        val read: TownSnapshot = (town().read() as TownReadResult.Read).town

        assertEquals(1, read.releasedLessons.single().enteringWordCount)
    }

    @Test
    fun `reads that no band has started`() = runTest {
        api.enqueue(json(200, LESSON_TOWN))

        val read: TownSnapshot = (town().read() as TownReadResult.Read).town

        assertEquals(false, read.hasBandStarted)
    }

    @Test
    fun `reads that a band has started`() = runTest {
        api.enqueue(json(200, LESSON_TOWN.replace(""""hasBandStarted":false""", """"hasBandStarted":true""")))

        val read: TownSnapshot = (town().read() as TownReadResult.Read).town

        assertEquals(true, read.hasBandStarted)
    }

    @Test
    fun `reads the held words of a started band`() = runTest {
        api.enqueue(
            json(
                200,
                LESSON_TOWN.replace(""""bandLines":[]""", """"bandLines":[{"band":1,"count":12,"total":875}]"""),
            ),
        )

        val read: TownSnapshot = (town().read() as TownReadResult.Read).town

        assertEquals(listOf(TownSnapshot.BandLine(PlacementBand.First, count = 12, total = 875)), read.bandLines)
    }

    @Test
    fun `answers unreachable for a band line on a band the client does not know`() = runTest {
        api.enqueue(
            json(
                200,
                LESSON_TOWN.replace(""""bandLines":[]""", """"bandLines":[{"band":4,"count":12,"total":875}]"""),
            ),
        )

        assertEquals(TownReadResult.Unreachable, town().read())
    }

    @Test
    fun `reads no band line before a band starts`() = runTest {
        api.enqueue(json(200, LESSON_TOWN))

        val read: TownSnapshot = (town().read() as TownReadResult.Read).town

        assertEquals(emptyList<TownSnapshot.BandLine>(), read.bandLines)
    }

    @Test
    fun `reads each earned skill with its resource and percent`() = runTest {
        api.enqueue(json(200, LESSON_TOWN))

        val read: TownSnapshot = (town().read() as TownReadResult.Read).town

        assertEquals(
            listOf(TownSnapshot.EarnedSkill(firstLesson, TownResourceKind.Food, ratePercent = 5)),
            read.skills,
        )
    }

    @Test
    fun `reads the learning cap and the words in learning`() = runTest {
        api.enqueue(json(200, LESSON_TOWN))

        val read: TownSnapshot = (town().read() as TownReadResult.Read).town

        assertEquals(
            TownSnapshot.Learning(
                cap = 10,
                inLearning = 8,
                retainedWords = null,
                nextInLearningDueAt = Instant.parse("2026-11-14T09:30:00Z"),
            ),
            read.learning,
        )
    }

    @Test
    fun `reads the running lesson with its instants`() = runTest {
        api.enqueue(json(200, LESSON_TOWN))

        val read: TownSnapshot = (town().read() as TownReadResult.Read).town

        assertEquals(
            TownSnapshot.LessonSlot(
                lesson = firstLesson,
                startedAt = Instant.parse("2026-11-05T10:00:00.000Z"),
                finishesAt = Instant.parse("2026-11-05T10:20:00.000Z"),
            ),
            read.lessonSlot,
        )
    }

    @Test
    fun `answers unreachable for a skill on a resource the client does not know`() = runTest {
        api.enqueue(json(200, LESSON_TOWN.replace(""""resource":"food","ratePercent":5,"earnedAt"""", UNKNOWN_SKILL)))

        assertEquals(TownReadResult.Unreachable, town().read())
    }

    @Test
    fun `answers unreachable for a lesson on a resource the client does not know`() = runTest {
        api.enqueue(json(200, LESSON_TOWN.replace(""""skill":{"resource":"food"""", """"skill":{"resource":"oil"""")))

        assertEquals(TownReadResult.Unreachable, town().read())
    }

    @Test
    fun `starts a lesson by naming only the lesson`() = runTest {
        api.enqueue(json(200, LESSON_TOWN))

        town().startLesson(firstLesson)

        val request: RecordedRequest = api.takeRequestWithin()
        assertEquals("POST /api/town/lessons", "${request.method} ${request.url.encodedPath}")
        assertEquals("""{"lessonId":"lesson-1"}""", request.body?.utf8())
    }

    @Test
    fun `stops a lesson by its id`() = runTest {
        api.enqueue(json(200, LESSON_TOWN))

        town().stopLesson(firstLesson)

        val request: RecordedRequest = api.takeRequestWithin()
        assertEquals("DELETE /api/town/lessons/lesson-1", "${request.method} ${request.url.encodedPath}")
    }

    @Test
    fun `answers the town a started lesson returns`() = runTest {
        api.enqueue(json(200, LESSON_TOWN))

        val answer: TownLessonResult = town().startLesson(firstLesson)

        assertEquals("Riverton", (answer as TownLessonResult.Answered).town.name)
    }

    @Test
    fun `answers the town a stopped lesson returns`() = runTest {
        api.enqueue(json(200, LESSON_TOWN))

        val answer: TownLessonResult = town().stopLesson(firstLesson)

        assertEquals("Riverton", (answer as TownLessonResult.Answered).town.name)
    }

    @Test
    fun `carries the cap and the words in learning of a refused lesson`() = runTest {
        api.enqueue(
            json(409, """{"kind":"LearningCapReached","params":{"learningCap":10,"cardsInLearning":8}}"""),
        )

        assertEquals(
            TownLessonResult.Refused(TownLessonRefusal.LearningCapReached(cap = 10, inLearning = 8)),
            town().startLesson(firstLesson),
        )
    }

    @Test
    fun `reads each bare refusal of a lesson`() = runTest {
        val refusals: Map<String, TownLessonRefusal> = mapOf(
            "StudySlotBusy" to TownLessonRefusal.StudySlotBusy,
            "LessonSchoolTooLow" to TownLessonRefusal.LessonSchoolTooLow,
            "LessonAlreadyStudied" to TownLessonRefusal.LessonAlreadyStudied,
            "LessonUnderStudy" to TownLessonRefusal.LessonUnderStudy,
            "LessonStudyNotFound" to TownLessonRefusal.LessonStudyNotFound,
            "TownNotFound" to TownLessonRefusal.TownNotFound,
        )
        val answers: Map<String, TownLessonResult> = refusals.keys.associateWith { kind: String ->
            api.enqueue(json(409, """{"kind":"$kind"}"""))
            town().startLesson(firstLesson)
        }

        assertEquals(refusals.mapValues { (_, refusal) -> TownLessonResult.Refused(refusal) }, answers)
    }

    @Test
    fun `answers an unknown refusal of a lesson as unrecognized`() = runTest {
        api.enqueue(json(409, """{"kind":"QueueFull"}"""))

        assertEquals(TownLessonResult.Refused(TownLessonRefusal.Unrecognized), town().stopLesson(firstLesson))
    }

    @Test
    fun `answers a refusal with other params as unrecognized`() = runTest {
        api.enqueue(json(409, """{"kind":"WaitingListFull","params":{"cap":2}}"""))

        assertEquals(TownLessonResult.Refused(TownLessonRefusal.Unrecognized), town().startLesson(firstLesson))
    }

    @Test
    fun `answers unreachable when a lesson gets an empty refusal`() = runTest {
        api.enqueue(MockResponse.Builder().code(404).build())

        assertEquals(TownLessonResult.Unreachable, town().startLesson(firstLesson))
    }

    @Test
    fun `answers unreachable when a lesson gets a malformed town`() = runTest {
        api.enqueue(json(200, LESSON_TOWN.replace(""""label":"town"""", """"label":"village"""")))

        assertEquals(TownLessonResult.Unreachable, town().stopLesson(firstLesson))
    }

    @Test
    fun `answers unreachable when a lesson gets a town read at an instant that is not a date`() = runTest {
        api.enqueue(json(200, LESSON_TOWN.replace("2026-11-05T10:05:00.000Z", "soon")))

        assertEquals(TownLessonResult.Unreachable, town().stopLesson(firstLesson))
    }

    @Test
    fun `answers unreachable when a lesson cannot reach the api`() = runTest {
        api.close()

        assertEquals(TownLessonResult.Unreachable, town().startLesson(firstLesson))
    }

    @Test
    fun `reads the released lessons apart from the lessons`() = runTest {
        api.enqueue(json(200, TOWN.replace(""""releasedLessons":[]""", """"releasedLessons":[$ONE_WORD_RELEASED]""")))

        val read: TownSnapshot = (town().read() as TownReadResult.Read).town

        assertEquals(
            listOf(
                TownSnapshot.ReleasedLesson(
                    id = LessonId("released-2-1"),
                    band = PlacementBand.Second,
                    position = 1,
                    duration = 5.minutes,
                    requiredSchoolLevel = 1,
                    isStudied = false,
                    wordCount = 1,
                    enteringWordCount = 1,
                    readings = emptyList(),
                    standings = listOf(WordStanding.NotStarted),
                ),
            ),
            read.releasedLessons,
        )
    }

    @Test
    fun `reads the words of a released lesson`() = runTest {
        api.enqueue(json(200, TOWN.replace(""""releasedLessons":[]""", """"releasedLessons":[$READ_RELEASED]""")))

        val read: TownSnapshot = (town().read() as TownReadResult.Read).town

        assertEquals(
            listOf(
                TownSnapshot.WordReading(
                    id = WordId("word-1"),
                    word = "ticket",
                    frame = listOf(
                        FrameSpan(text = "I buy a ", support = null),
                        FrameSpan(text = "ticket", support = null),
                        FrameSpan(text = ".", support = null),
                    ),
                    support = null,
                ),
            ),
            read.releasedLessons.single().readings,
        )
    }

    @Test
    fun `reads the standing of each word of a released lesson`() = runTest {
        api.enqueue(json(200, TOWN.replace(""""releasedLessons":[]""", """"releasedLessons":[$READ_RELEASED]""")))

        val read: TownSnapshot = (town().read() as TownReadResult.Read).town

        assertEquals(listOf(WordStanding.Recall), read.releasedLessons.single().standings)
    }

    @Test
    fun `never adds a released lesson to the lessons`() = runTest {
        api.enqueue(json(200, TOWN.replace(""""releasedLessons":[]""", """"releasedLessons":[$ONE_WORD_RELEASED]""")))

        val read: TownSnapshot = (town().read() as TownReadResult.Read).town

        assertEquals(emptyList<TownSnapshot.Lesson>(), read.lessons)
    }

    @Test
    fun `answers unreachable for a released lesson on a band the client does not know`() = runTest {
        val unknownBand: String = ONE_WORD_RELEASED.replace(""""band":2""", """"band":7""")
        api.enqueue(json(200, TOWN.replace(""""releasedLessons":[]""", """"releasedLessons":[$unknownBand]""")))

        assertEquals(TownReadResult.Unreachable, town().read())
    }

    @Test
    fun `reads when the next word in learning is due`() = runTest {
        val noneInLearning: String = """"inLearning":0,"retainedWords":null,"nextInLearningDueAt":null"""
        val eightInLearning: String =
            """"inLearning":8,"retainedWords":null,"nextInLearningDueAt":"2026-11-14T09:30:00.000Z""""
        api.enqueue(json(200, TOWN.replace(noneInLearning, eightInLearning)))

        val read: TownSnapshot = (town().read() as TownReadResult.Read).town

        assertEquals(Instant.parse("2026-11-14T09:30:00Z"), read.learning.nextInLearningDueAt)
    }

    @Test
    fun `reads no instant when no word is in learning`() = runTest {
        api.enqueue(json(200, TOWN))

        val read: TownSnapshot = (town().read() as TownReadResult.Read).town

        assertEquals(null, read.learning.nextInLearningDueAt)
    }

    @Test
    fun `reads the title of each open text on the town read`() = runTest {
        api.enqueue(json(200, townWithTexts(TEXT_TITLE)))

        val read: TownSnapshot = (town().read() as TownReadResult.Read).town

        assertEquals(listOf(TownSnapshot.TextTitle(TextId("text-1"), "A New Course")), read.texts)
    }

    @Test
    fun `reads no text while the stage has opened none`() = runTest {
        api.enqueue(json(200, townWithTexts("")))

        val read: TownSnapshot = (town().read() as TownReadResult.Read).town

        assertEquals(emptyList<TownSnapshot.TextTitle>(), read.texts)
    }

    private fun townWithTexts(texts: String): String = TOWN.replace(""""texts":[]""", """"texts":[$texts]""")

    private companion object {
        const val TEXT_TITLE: String = """{"id":"text-1","title":"A New Course"}"""
        const val ONE_WORD_RELEASED: String =
            """{"id":"released-2-1","band":2,"position":1,"durationSeconds":300,"requiredSchoolLevel":1,""" +
                """"isStudied":false,"words":[{"wordId":"word-1","standing":"notStarted","reading":null,""" +
                """"support":null}],"enteringWordCount":1}"""
        const val READ_RELEASED: String =
            """{"id":"released-2-1","band":2,"position":1,"durationSeconds":300,"requiredSchoolLevel":1,""" +
                """"isStudied":true,"words":[{"wordId":"word-1","standing":"recall","reading":""" +
                """{"word":"ticket","frame":[{"text":"I buy a ","support":null},""" +
                """{"text":"ticket","support":null},{"text":".","support":null}]},"support":null}],""" +
                """"enteringWordCount":1}"""
        const val UNKNOWN_SKILL: String = """"resource":"oil","ratePercent":5,"earnedAt""""
        const val STOCK: String = """{"amount":120,"ratePerHour":30.5,"capacity":1000,"fullAt":null}"""
        const val LESSON: String =
            """{"id":"lesson-1","theme":"A day in town","durationSeconds":150,"requiredSchoolLevel":2,""" +
                """"skill":{"resource":"food","ratePercent":5},"enteringWordCount":1,"isStudied":true,""" +
                """"words":[{"wordId":"word-1","standing":"recognize",""" +
                """"reading":{"word":"home","frame":[{"text":"This is my home.","support":null}]},""" +
                """"support":{"shown":"beside","text":"hogar","language":"es"}},""" +
                """{"wordId":"word-2","standing":"retained","reading":null,"support":null}]}"""
        const val RELEASED: String =
            """{"id":"released-2-1","band":2,"position":1,"durationSeconds":300,"requiredSchoolLevel":1,""" +
                """"isStudied":false,"words":[""" +
                """{"wordId":"word-1","standing":"notStarted","reading":null,"support":null},""" +
                """{"wordId":"word-2","standing":"notStarted","reading":null,"support":null}],""" +
                """"enteringWordCount":1}"""
        const val SKILL: String =
            """{"lessonId":"lesson-1","resource":"food","ratePercent":5,"earnedAt":"2026-11-04T10:00:00.000Z"}"""
        const val LESSON_TOWN: String =
            """{"name":"Riverton","label":"town","site":{"region":1,"area":1,"site":1},"terrain":"fields",""" +
                """"season":null,"stocks":{"money":$STOCK,"food":$STOCK,"power":$STOCK,"material":$STOCK},""" +
                """"people":{"supplied":10,"free":4,"atWork":6},""" +
                """"buildings":{"homes":$FLAT,"farm":$FLAT,"factory":$FLAT,"powerStation":$FLAT,""" +
                """"storage":$FLAT,"school":$FLAT,"office":$FLAT},""" +
                """"work":{"slot":null,"waitingList":[],"cap":2},""" +
                """"hiring":$HIRING,"job":null,""" +
                """"lessons":[$LESSON],"releasedLessons":[],"texts":[],"dueHoldoutChecks":[],""" +
                """"hasBandStarted":false,"bandLines":[],"skills":[$SKILL],""" +
                """"lessonSlot":{"lessonId":"lesson-1","startedAt":"2026-11-05T10:00:00.000Z",""" +
                """"finishesAt":"2026-11-05T10:20:00.000Z"},""" +
                """"learning":{"cap":10,"inLearning":8,"retainedWords":null,""" +
                """"nextInLearningDueAt":"2026-11-14T09:30:00.000Z"},""" +
                """"stableWordCount":0,"retainedWordCount":0,""" +
                """"nextStep":{"kind":"caughtUp","reason":"lessonsDone","goal":null,"text":null},"tip":null,""" +
                """"chromePhase":"scaffold","scaffold":"es","scaffoldVersion":0,"nextDueAt":null,"away":null,""" +
                """"readAt":"2026-11-05T10:05:00.000Z"}"""
    }
}
