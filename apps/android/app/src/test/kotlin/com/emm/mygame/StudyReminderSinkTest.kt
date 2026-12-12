package com.emm.mygame

import android.content.Context
import android.content.SharedPreferences
import com.emm.mygame.core.model.learning.DueReview
import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.reminder.StudyReminderChoice
import com.emm.mygame.core.model.report.TownReport
import com.emm.mygame.core.projection.StudyReminderFacts
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.reminder.StudyReminderSink
import com.emm.mygame.reminder.StudyReminderStore
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.time.LocalTime
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
class StudyReminderSinkTest {

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val preferences: SharedPreferences = preferencesFile()

    private val store: StudyReminderStore = StudyReminderStore(preferences, onChange = { _, _ -> })

    private val readAt: Instant = Instant.parse("2026-11-17T09:00:00Z")

    private val nextDueAt: Instant = Instant.parse("2026-11-19T09:00:00Z")

    private val reminderOn: StudyReminderChoice = StudyReminderChoice(isOn = true, time = LocalTime.of(19, 0))

    private val lessonToStudy: LearnerNextStep = LearnerNextStep.LessonToStudy(LessonId("lesson-2"), text = null)

    private val caughtUp: LearnerNextStep = LearnerNextStep.CaughtUp(text = null)

    private val reviewsStep: LearnerNextStep = LearnerNextStep.Reviews(count = 3, readFirst = emptyList())

    @Test
    fun `a learner with a lesson to study stores the next due instant with the lesson ready`() = runTest {
        sink().learnerAnswered(answeredLearner(lessonToStudy), areCardsFresh = true)

        assertEquals(StudyReminderFacts(cardsWaitingFrom = nextDueAt, isLessonReady = true), store.facts.value)
    }

    @Test
    fun `a caught-up learner waits from the next due instant`() = runTest {
        sink().learnerAnswered(answeredLearner(caughtUp), areCardsFresh = true)

        assertEquals(StudyReminderFacts(cardsWaitingFrom = nextDueAt), store.facts.value)
    }

    @Test
    fun `a learner on the reviews step waits from its read`() = runTest {
        sink().learnerAnswered(answeredLearner(reviewsStep), areCardsFresh = true)

        assertEquals(StudyReminderFacts(cardsWaitingFrom = readAt), store.facts.value)
    }

    @Test
    fun `a learner answer newer than a reviews read decides the cards`() = runTest {
        val sink: StudyReminderSink = sink()
        sink.reviewsAnswered(nothingDue)

        sink.learnerAnswered(answeredLearner(reviewsStep), areCardsFresh = true)

        assertEquals(StudyReminderFacts(cardsWaitingFrom = readAt), store.facts.value)
    }

    @Test
    fun `a learner answer older than a reviews read keeps that read's cards with its own lesson ready`() = runTest {
        val sink: StudyReminderSink = sink()
        sink.reviewsAnswered(nothingDue)
        val olderLearner: LearnerSnapshot = answeredLearner(lessonToStudy).copy(nextDueAt = null)

        sink.learnerAnswered(olderLearner, areCardsFresh = false)

        assertEquals(StudyReminderFacts(cardsWaitingFrom = nextDueAt, isLessonReady = true), store.facts.value)
    }

    @Test
    fun `a reviews answer with a due card waits from its read`() = runTest {
        sink().reviewsAnswered(DueReviews(listOf(dueCard), readFirst = emptyList(), nextDueAt = null, readAt = readAt))

        assertEquals(StudyReminderFacts(cardsWaitingFrom = readAt), store.facts.value)
    }

    @Test
    fun `a Report answer with due cards waits from its read`() = runTest {
        val reportReadAt: Instant = Instant.parse("2026-11-17T09:00:42Z")

        sink().reportAnswered(reportOf(dueCount = 2, readAt = reportReadAt))

        assertEquals(StudyReminderFacts(cardsWaitingFrom = reportReadAt), store.facts.value)
    }

    @Test
    fun `asks the learner once after a reviews answer with nothing due while on`() = runTest {
        store.choose(reminderOn)

        sink().reviewsAnswered(nothingDue)
        runCurrent()

        assertEquals(1, learner.readCount)
    }

    @Test
    fun `asks the learner once after a Report answer with nothing due while on`() = runTest {
        store.choose(reminderOn)

        sink().reportAnswered(reportOf(dueCount = 0, readAt = readAt))
        runCurrent()

        assertEquals(1, learner.readCount)
    }

    @Test
    fun `asks nothing after a Report with due cards`() = runTest {
        store.choose(reminderOn)

        sink().reportAnswered(reportOf(dueCount = 2, readAt = readAt))
        runCurrent()

        assertEquals(0, learner.readCount)
    }

    @Test
    fun `asks nothing while cards are due`() = runTest {
        store.choose(reminderOn)

        sink().reviewsAnswered(DueReviews(listOf(dueCard), readFirst = emptyList(), nextDueAt = null, readAt = readAt))
        runCurrent()

        assertEquals(0, learner.readCount)
    }

    @Test
    fun `asks nothing while off`() = runTest {
        val sink: StudyReminderSink = sink()

        sink.reviewsAnswered(nothingDue)
        sink.reportAnswered(reportOf(dueCount = 0, readAt = readAt))
        runCurrent()

        assertEquals(0, learner.readCount)
    }

    @Test
    fun `a learner answer never asks a read`() = runTest {
        store.choose(reminderOn)

        sink().learnerAnswered(answeredLearner(caughtUp), areCardsFresh = true)
        runCurrent()

        assertEquals(0, learner.readCount)
    }

    @Test
    fun `a session change clears the switch, the time and the facts`() = runTest {
        store.choose(StudyReminderChoice(isOn = true, time = LocalTime.of(7, 30)))
        val sink: StudyReminderSink = sink()
        sink.reportAnswered(reportOf(dueCount = 2, readAt = readAt))

        sink.sessionChanged()

        assertEquals(StudyReminderChoice.firstChoice to StudyReminderFacts(), store.choice.value to store.facts.value)
    }

    @Test
    fun `a new store over the same file reads nothing after a session change`() = runTest {
        store.choose(reminderOn)
        store.fold { StudyReminderFacts(isLessonReady = true) }
        val unopenedStore: Lazy<StudyReminderStore> = lazy {
            StudyReminderStore(preferencesFile(), onChange = { _, _ -> })
        }

        StudyReminderSink(store = unopenedStore, learner = { learner }, scope = backgroundScope).sessionChanged()

        val restarted: StudyReminderStore = StudyReminderStore(preferencesFile(), onChange = { _, _ -> })

        assertEquals(
            StudyReminderChoice.firstChoice to StudyReminderFacts(),
            restarted.choice.value to restarted.facts.value,
        )
    }

    private fun preferencesFile(): SharedPreferences =
        RuntimeEnvironment.getApplication().getSharedPreferences("study-reminder-test", Context.MODE_PRIVATE)

    private fun TestScope.sink(): StudyReminderSink =
        StudyReminderSink(store = lazyOf(store), learner = { learner }, scope = backgroundScope)

    private val nothingDue: DueReviews =
        DueReviews(due = emptyList(), readFirst = emptyList(), nextDueAt = nextDueAt, readAt = readAt)

    private val dueCard: DueReview.Recall = DueReview.Recall(
        wordId = WordId("lesson-1-1"),
        lesson = LessonId("lesson-1"),
        dueAt = readAt,
        gloss = "hogar",
        gappedFrame = emptyList(),
    )

    private fun reportOf(dueCount: Int, readAt: Instant): TownReport = TownReport(
        dueCount = dueCount,
        readFirst = emptyList(),
        nextDueAt = nextDueAt,
        news = emptyList(),
        readAt = readAt,
    )

    private fun answeredLearner(nextStep: LearnerNextStep): LearnerSnapshot =
        learnerOf(readAt, nextStep = nextStep, nextDueAt = nextDueAt)
}
