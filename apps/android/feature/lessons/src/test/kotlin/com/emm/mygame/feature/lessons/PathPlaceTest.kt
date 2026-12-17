package com.emm.mygame.feature.lessons

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.LessonStartResult
import com.emm.mygame.core.model.learning.reads.failedReadRetry
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.core.testing.reviewsStepOf
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PathPlaceTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val workLesson: LessonId = LessonId("lesson-3")

    private fun learnerAt(nextStep: LearnerNextStep): LearnerSnapshot = learnerOf(
        lessons = listOf(
            learnerLessonOf(firstLesson),
            learnerLessonOf(secondLesson),
            learnerLessonOf(workLesson, topic = LearnerSnapshot.Topic.Work),
        ),
        nextStep = nextStep,
    )

    private fun learnerStudying(lesson: LessonId): LearnerSnapshot =
        learnerAt(LearnerNextStep.LessonToStudy(lesson, text = null))

    private fun TestScope.pathReading(read: LearnerSnapshot): LessonsViewModel = lessonsReadingFrom(learner, read)

    private fun placeOf(viewModel: LessonsViewModel): Pair<LearnerSnapshot.Topic, PathNodeId?> =
        contentOf(viewModel).place.let { place: LessonsUiState.PathPlace -> place.topic to place.card }

    private fun TestScope.returnTo(viewModel: LessonsViewModel, read: LearnerSnapshot) {
        viewModel.onIntent(LessonsIntent.ScreenHidden)
        learner.answerRead(LearnerReadResult.Read(read))
        viewModel.onIntent(LessonsIntent.ScreenShown)
        runCurrent()
    }

    @Test
    fun `the path opens on the topic of the next step, with its card open`() = runTest {
        val viewModel: LessonsViewModel = pathReading(learnerStudying(workLesson))

        assertEquals(LearnerSnapshot.Topic.Work to PathNodeId.Lesson(workLesson), placeOf(viewModel))
    }

    @Test
    fun `the path opens on the reviews' card when the reviews are now`() = runTest {
        val viewModel: LessonsViewModel = pathReading(
            learnerAt(reviewsStepOf(count = 5, nextLesson = workLesson)),
        )

        assertEquals(LearnerSnapshot.Topic.Work to PathNodeId.Reviews, placeOf(viewModel))
    }

    @Test
    fun `the path of a learner who is caught up opens on the last lesson's topic with no card`() = runTest {
        val viewModel: LessonsViewModel = pathReading(learnerAt(LearnerNextStep.CaughtUp(text = null)))

        assertEquals(LearnerSnapshot.Topic.Work to null, placeOf(viewModel))
    }

    @Test
    fun `opening a card closes the other`() = runTest {
        val viewModel: LessonsViewModel = pathReading(learnerStudying(firstLesson))

        viewModel.onIntent(LessonsIntent.NodeTapped(PathNodeId.Lesson(secondLesson)))

        assertEquals(PathNodeId.Lesson(secondLesson), contentOf(viewModel).place.card)
    }

    @Test
    fun `a tap on an open card's node closes it`() = runTest {
        val viewModel: LessonsViewModel = pathReading(learnerStudying(firstLesson))

        viewModel.onIntent(LessonsIntent.NodeTapped(PathNodeId.Lesson(firstLesson)))

        assertEquals(null, contentOf(viewModel).place.card)
    }

    @Test
    fun `the other topic opens with no card`() = runTest {
        val viewModel: LessonsViewModel = pathReading(learnerStudying(firstLesson))

        viewModel.onIntent(LessonsIntent.TopicTapped(LearnerSnapshot.Topic.Work))

        assertEquals(LearnerSnapshot.Topic.Work to null, placeOf(viewModel))
    }

    @Test
    fun `the topic of now opens again with now's card`() = runTest {
        val viewModel: LessonsViewModel = pathReading(learnerStudying(firstLesson))
        viewModel.onIntent(LessonsIntent.TopicTapped(LearnerSnapshot.Topic.Work))

        viewModel.onIntent(LessonsIntent.TopicTapped(LearnerSnapshot.Topic.DayToDay))

        assertEquals(LearnerSnapshot.Topic.DayToDay to PathNodeId.Lesson(firstLesson), placeOf(viewModel))
    }

    @Test
    fun `a tap on the open topic leaves the open card`() = runTest {
        val viewModel: LessonsViewModel = pathReading(learnerStudying(firstLesson))
        viewModel.onIntent(LessonsIntent.NodeTapped(PathNodeId.Lesson(secondLesson)))

        viewModel.onIntent(LessonsIntent.TopicTapped(LearnerSnapshot.Topic.DayToDay))

        assertEquals(PathNodeId.Lesson(secondLesson), contentOf(viewModel).place.card)
    }

    @Test
    fun `with now on the other topic, one button goes there`() = runTest {
        val viewModel: LessonsViewModel = pathReading(learnerStudying(firstLesson))
        viewModel.onIntent(LessonsIntent.TopicTapped(LearnerSnapshot.Topic.Work))

        viewModel.onIntent(LessonsIntent.NowTapped)

        assertEquals(LearnerSnapshot.Topic.DayToDay to PathNodeId.Lesson(firstLesson), placeOf(viewModel))
    }

    @Test
    fun `the path stays where the learner is when now moves on under it`() = runTest {
        val viewModel: LessonsViewModel =
            pathReading(learnerStudying(firstLesson).copy(nextDueAt = readInstant + 10.seconds))
        val workIsNow: LearnerSnapshot = learnerStudying(workLesson).copy(readAt = readInstant + 10.seconds)
        learner.answerRead(LearnerReadResult.Read(workIsNow))

        advanceTimeBy(11.seconds)
        runCurrent()

        assertEquals(PathNodeId.Lesson(workLesson), contentOf(viewModel).now)
        assertEquals(LearnerSnapshot.Topic.DayToDay to PathNodeId.Lesson(firstLesson), placeOf(viewModel))
    }

    private fun TestScope.moveNowToWork(viewModel: LessonsViewModel) {
        learner.answerRead(
            LearnerReadResult.Read(learnerStudying(workLesson).copy(readAt = readInstant + 10.seconds)),
        )
        advanceTimeBy(11.seconds)
        runCurrent()
        assertEquals(PathNodeId.Lesson(workLesson), contentOf(viewModel).now)
    }

    @Test
    fun `the path stays under a learner who came back to a failed read once it has answered`() = runTest {
        learner.answerRead(LearnerReadResult.Unreachable)
        val viewModel: LessonsViewModel = lessonsViewModelOf(learner)
        runCurrent()
        returnTo(viewModel, learnerStudying(firstLesson).copy(nextDueAt = readInstant + 10.seconds))

        moveNowToWork(viewModel)

        assertEquals(LearnerSnapshot.Topic.DayToDay to PathNodeId.Lesson(firstLesson), placeOf(viewModel))
    }

    @Test
    fun `the path stays under a learner who left while it loaded once the read has answered`() = runTest {
        val viewModel: LessonsViewModel = lessonsViewModelOf(learner)
        runCurrent()
        returnTo(viewModel, learnerStudying(firstLesson).copy(nextDueAt = readInstant + 10.seconds))

        moveNowToWork(viewModel)

        assertEquals(LearnerSnapshot.Topic.DayToDay to PathNodeId.Lesson(firstLesson), placeOf(viewModel))
    }

    @Test
    fun `a tap before the read on return has answered keeps the path where it is`() = runTest {
        val viewModel: LessonsViewModel = pathReading(learnerStudying(firstLesson))
        viewModel.onIntent(LessonsIntent.ScreenHidden)
        learner.answerRead(LearnerReadResult.Unreachable)
        viewModel.onIntent(LessonsIntent.ScreenShown)
        runCurrent()
        viewModel.onIntent(LessonsIntent.NodeTapped(PathNodeId.Lesson(secondLesson)))

        learner.answerRead(LearnerReadResult.Read(learnerStudying(workLesson)))
        advanceTimeBy(failedReadRetry + 1.seconds)
        runCurrent()

        assertEquals(PathNodeId.Lesson(workLesson), contentOf(viewModel).now)
        assertEquals(LearnerSnapshot.Topic.DayToDay to PathNodeId.Lesson(secondLesson), placeOf(viewModel))
    }

    @Test
    fun `a start refused before the read on return has answered keeps the path where it is`() = runTest {
        val viewModel: LessonsViewModel = pathReading(learnerStudying(firstLesson))
        viewModel.onIntent(LessonsIntent.ScreenHidden)
        learner.answerRead(LearnerReadResult.Unreachable)
        viewModel.onIntent(LessonsIntent.ScreenShown)
        runCurrent()
        learner.answerStart(LessonStartResult.Unreachable)
        viewModel.onIntent(LessonsIntent.StudyTapped(firstLesson))

        learner.answerRead(LearnerReadResult.Read(learnerStudying(workLesson)))
        advanceTimeBy(failedReadRetry + 1.seconds)
        runCurrent()

        assertEquals(PathNodeId.Lesson(workLesson), contentOf(viewModel).now)
        assertEquals(LearnerSnapshot.Topic.DayToDay to PathNodeId.Lesson(firstLesson), placeOf(viewModel))
    }

    @Test
    fun `a learner who comes back to a new now finds its card open`() = runTest {
        val viewModel: LessonsViewModel = pathReading(learnerStudying(firstLesson))

        returnTo(viewModel, learnerStudying(workLesson))

        assertEquals(LearnerSnapshot.Topic.Work to PathNodeId.Lesson(workLesson), placeOf(viewModel))
    }

    @Test
    fun `a learner who comes back to the same now finds the card they left open`() = runTest {
        val viewModel: LessonsViewModel = pathReading(learnerStudying(firstLesson))
        viewModel.onIntent(LessonsIntent.NodeTapped(PathNodeId.Lesson(secondLesson)))

        returnTo(viewModel, learnerStudying(firstLesson))

        assertEquals(PathNodeId.Lesson(secondLesson), contentOf(viewModel).place.card)
    }

    @Test
    fun `a learner who comes back from a lesson started ahead finds now's card open`() = runTest {
        val viewModel: LessonsViewModel = pathReading(learnerStudying(firstLesson))
        viewModel.onIntent(LessonsIntent.NodeTapped(PathNodeId.Lesson(secondLesson)))
        val secondBegun: LearnerNextStep =
            reviewsStepOf(count = 5, readFirst = listOf(secondLesson), nextLesson = firstLesson)
        learner.answerStart(LessonStartResult.Started(learnerAt(secondBegun)))
        viewModel.onIntent(LessonsIntent.StudyTapped(secondLesson))
        runCurrent()

        returnTo(viewModel, learnerStudying(firstLesson))

        assertEquals(PathNodeId.Lesson(firstLesson), contentOf(viewModel).place.card)
    }
}
