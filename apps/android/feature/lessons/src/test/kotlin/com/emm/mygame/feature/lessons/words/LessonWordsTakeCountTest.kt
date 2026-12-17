package com.emm.mygame.feature.lessons.words

import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.core.testing.TestClock
import com.emm.mygame.feature.lessons.learnerLessonOf
import com.emm.mygame.feature.lessons.readInstant
import com.emm.mygame.feature.lessons.learnerOf
import com.emm.mygame.core.ui.voice.VoiceControlsState.Recorder
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class LessonWordsTakeCountTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val learning: FakeLearningRepository = FakeLearningRepository()

    private val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)

    private val read: LearnerSnapshot =
        learnerOf(lessons = listOf(learnerLessonOf(readings = listOf(homeWord, waterWord))))

    private fun TestScope.reading(clock: Clock = TestClock(testScheduler, readInstant)): LessonWordsViewModel =
        lessonWordsReadingFrom(learner, learning, read, recorder = recorder, clock = clock)

    private fun TestScope.recording(): LessonWordsViewModel {
        val viewModel: LessonWordsViewModel = reading()
        tap(viewModel, LessonWordsIntent.RecordTapped)
        return viewModel
    }

    private fun TestScope.tap(viewModel: LessonWordsViewModel, vararg intents: LessonWordsIntent) {
        intents.forEach(viewModel::onIntent)
        runCurrent()
    }

    private fun TestScope.recorderAfter(wait: Duration, viewModel: LessonWordsViewModel): Recorder {
        advanceTimeBy(wait)
        runCurrent()
        return readingOf(viewModel).voice.recorder
    }

    @Test
    fun `the count starts at the recorder's confirmed start, never at the tap`() = runTest {
        val viewModel: LessonWordsViewModel = reading()
        recorder.pauseQueue()
        tap(viewModel, LessonWordsIntent.RecordTapped)
        val beforeStart: Recorder = recorderAfter(3.seconds, viewModel)

        recorder.resumeQueue()
        runCurrent()

        assertEquals(
            listOf(Recorder.Ready, Recorder.Recording(left = 15.seconds)),
            listOf(beforeStart, readingOf(viewModel).voice.recorder),
        )
    }

    @Test
    fun `the time left is rounded up to the whole second`() = runTest {
        val viewModel: LessonWordsViewModel = recording()

        assertEquals(
            listOf(Recorder.Recording(left = 15.seconds), Recorder.Recording(left = 14.seconds)),
            listOf(recorderAfter(999.milliseconds, viewModel), recorderAfter(1.milliseconds, viewModel)),
        )
    }

    @Test
    fun `a tick that comes late draws the time the take has left`() = runTest {
        val clock = AheadClock(TestClock(testScheduler, readInstant))
        val viewModel: LessonWordsViewModel = reading(clock)
        tap(viewModel, LessonWordsIntent.RecordTapped)

        clock.ahead = 2.seconds

        assertEquals(Recorder.Recording(left = 12.seconds), recorderAfter(1.seconds, viewModel))
    }

    @Test
    fun `the tick after a late one comes at the take's whole second`() = runTest {
        val clock = AheadClock(TestClock(testScheduler, readInstant))
        val viewModel: LessonWordsViewModel = reading(clock)
        tap(viewModel, LessonWordsIntent.RecordTapped)

        clock.ahead = 300.milliseconds
        val lateTick: Recorder = recorderAfter(1.seconds, viewModel)

        assertEquals(
            listOf(Recorder.Recording(left = 14.seconds), Recorder.Recording(left = 13.seconds)),
            listOf(lateTick, recorderAfter(700.milliseconds, viewModel)),
        )
    }

    @Test
    fun `a phone clock set back during a take draws no more than 15 seconds`() = runTest {
        val clock = AheadClock(TestClock(testScheduler, readInstant))
        val viewModel: LessonWordsViewModel = reading(clock)
        tap(viewModel, LessonWordsIntent.RecordTapped)

        clock.ahead = -1.hours

        assertEquals(Recorder.Recording(left = 15.seconds), recorderAfter(1.seconds, viewModel))
    }

    @Test
    fun `a count at 0 does not end the take`() = runTest {
        val viewModel: LessonWordsViewModel = recording()

        val atZero: Recorder = recorderAfter(15.seconds, viewModel)
        val pastZero: Recorder = recorderAfter(5.seconds, viewModel)

        assertEquals(
            listOf(Recorder.Recording(left = Duration.ZERO), Recorder.Recording(left = Duration.ZERO), true),
            listOf(atZero, pastZero, recorder.isRecording),
        )
    }

    @Test
    fun `the next take counts from 15 seconds again`() = runTest {
        val viewModel: LessonWordsViewModel = recording()
        val firstTake: Recorder = recorderAfter(4.seconds, viewModel)

        tap(viewModel, LessonWordsIntent.StopTapped, LessonWordsIntent.RecordTapped)

        assertEquals(
            listOf(Recorder.Recording(left = 11.seconds), Recorder.Recording(left = 15.seconds)),
            listOf(firstTake, readingOf(viewModel).voice.recorder),
        )
    }

    @Test
    fun `Next word ends the count`() = runTest {
        val viewModel: LessonWordsViewModel = recording()

        tap(viewModel, LessonWordsIntent.NextWordTapped)

        assertEquals(Recorder.Ready, recorderAfter(2.seconds, viewModel))
    }

    @Test
    fun `a take that heard nothing ends the count`() = runTest {
        recorder.hold(FakePhoneRecorder.Microphone.Silent)
        val viewModel: LessonWordsViewModel = recording()

        tap(viewModel, LessonWordsIntent.StopTapped)

        assertEquals(Recorder.Ready, recorderAfter(2.seconds, viewModel))
    }

    @Test
    fun `a take the recorder failed puts Record back`() = runTest {
        val viewModel: LessonWordsViewModel = recording()

        recorder.fail()

        assertEquals(Recorder.Ready, recorderAfter(2.seconds, viewModel))
    }

    @Test
    fun `a take the recorder failed is not held`() = runTest {
        val viewModel: LessonWordsViewModel = recording()

        recorder.fail()
        runCurrent()

        assertEquals(
            listOf(false, emptySet<String>()),
            listOf(readingOf(viewModel).voice.hasTake, recorder.heldFrames),
        )
    }
}

private class AheadClock(private val clock: Clock) : Clock {

    var ahead: Duration = Duration.ZERO

    override fun now(): Instant = clock.now() + ahead
}
