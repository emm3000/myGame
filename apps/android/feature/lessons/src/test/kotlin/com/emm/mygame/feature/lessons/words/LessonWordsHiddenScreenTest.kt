package com.emm.mygame.feature.lessons.words

import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.feature.lessons.learnerLessonOf
import com.emm.mygame.feature.lessons.learnerOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LessonWordsHiddenScreenTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule()

    private val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)

    private val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)

    private val read: LearnerSnapshot = learnerOf(lessons = listOf(learnerLessonOf(readings = listOf(homeWord))))

    private fun TestScope.readingAfter(vararg intents: LessonWordsIntent): LessonWordsViewModel {
        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(
            FakeLearnerRepository(),
            FakeLearningRepository(),
            read,
            voice = voice,
            recorder = recorder,
        )
        intents.forEach { intent: LessonWordsIntent -> send(viewModel, intent) }
        return viewModel
    }

    private fun TestScope.send(viewModel: LessonWordsViewModel, intent: LessonWordsIntent) {
        viewModel.onIntent(intent)
        runCurrent()
    }

    @Test
    fun `Listen says nothing once the screen is hidden`() = runTest {
        readingAfter(LessonWordsIntent.ScreenHidden, LessonWordsIntent.ListenTapped)

        assertEquals(emptyList<List<String>>(), voice.said)
    }

    @Test
    fun `Record opens no microphone once the screen is hidden`() = runTest {
        readingAfter(LessonWordsIntent.ScreenHidden, LessonWordsIntent.RecordTapped)

        assertEquals(0, recorder.takeCount)
    }

    @Test
    fun `Play yours plays nothing once the screen is hidden`() = runTest {
        recorder.holdTake("This is my home.")

        readingAfter(LessonWordsIntent.ScreenHidden, LessonWordsIntent.PlayTakeTapped)

        assertEquals(emptyList<Int>(), recorder.played)
    }

    @Test
    fun `Listen speaks again once the screen is shown`() = runTest {
        readingAfter(LessonWordsIntent.ScreenHidden, LessonWordsIntent.ScreenShown, LessonWordsIntent.ListenTapped)

        assertEquals(listOf(listOf("home", "This is my home.")), voice.said)
    }

    @Test
    fun `Record starts a take again once the screen is shown`() = runTest {
        readingAfter(LessonWordsIntent.ScreenHidden, LessonWordsIntent.ScreenShown, LessonWordsIntent.RecordTapped)

        assertTrue("the microphone is closed", recorder.isRecording)
    }

    @Test
    fun `Play yours plays again once the screen is shown`() = runTest {
        recorder.holdTake("This is my home.")

        readingAfter(LessonWordsIntent.ScreenHidden, LessonWordsIntent.ScreenShown, LessonWordsIntent.PlayTakeTapped)

        assertEquals(listOf(1), recorder.played)
    }

    @Test
    fun `a microphone granted while the screen is hidden starts the take only once it is shown`() = runTest {
        recorder.allow(isAllowed = false)
        val viewModel: LessonWordsViewModel =
            readingAfter(LessonWordsIntent.RecordTapped, LessonWordsIntent.ScreenHidden)

        recorder.allow(isAllowed = true)
        send(viewModel, LessonWordsIntent.RecordAnswered(isGranted = true))
        val isRecordingWhileHidden: Boolean = recorder.isRecording
        send(viewModel, LessonWordsIntent.ScreenShown)

        assertEquals(listOf(false, true), listOf(isRecordingWhileHidden, recorder.isRecording))
    }

    @Test
    fun `a microphone granted while the screen is hidden opens once when the answer comes after it is shown`() =
        runTest {
            recorder.allow(isAllowed = false)
            val viewModel: LessonWordsViewModel =
                readingAfter(LessonWordsIntent.RecordTapped, LessonWordsIntent.ScreenHidden)
            recorder.allow(isAllowed = true)
            recorder.pauseQueue()

            send(viewModel, LessonWordsIntent.ScreenShown)
            send(viewModel, LessonWordsIntent.RecordAnswered(isGranted = true))
            recorder.resumeQueue()
            runCurrent()

            assertEquals(1, recorder.takeCount)
        }
}
