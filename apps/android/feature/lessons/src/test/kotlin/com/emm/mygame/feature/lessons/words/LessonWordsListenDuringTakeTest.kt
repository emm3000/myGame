package com.emm.mygame.feature.lessons.words

import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.core.ui.voice.VoiceControlsState
import com.emm.mygame.feature.lessons.learnerLessonOf
import com.emm.mygame.feature.lessons.learnerOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LessonWordsListenDuringTakeTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val learning: FakeLearningRepository = FakeLearningRepository()

    private val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)

    private val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)

    private val read: LearnerSnapshot =
        learnerOf(lessons = listOf(learnerLessonOf(readings = listOf(homeWord, waterWord))))

    private val homeLines: List<String> = listOf("home", "This is my home.")

    private val waterLines: List<String> = listOf("water", "I drink water.")

    private fun TestScope.reading(): LessonWordsViewModel =
        lessonWordsReadingFrom(learner, learning, read, voice = voice, recorder = recorder)

    private fun TestScope.recordingWithQueuePaused(): LessonWordsViewModel {
        val viewModel: LessonWordsViewModel = reading()
        tap(viewModel, LessonWordsIntent.RecordTapped)
        recorder.pauseQueue()
        return viewModel
    }

    private fun TestScope.tap(viewModel: LessonWordsViewModel, vararg intents: LessonWordsIntent) {
        intents.forEach(viewModel::onIntent)
        runCurrent()
    }

    private fun TestScope.saidBeforeAndAfterQueue(): List<List<List<String>>> {
        val saidBefore: List<List<String>> = voice.said
        recorder.resumeQueue()
        runCurrent()
        return listOf(saidBefore, voice.said)
    }

    @Test
    fun `Listen during a take keeps it`() = runTest {
        val viewModel: LessonWordsViewModel = reading()

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.ListenTapped)

        assertEquals(listOf(false, setOf("This is my home.")), listOf(recorder.isRecording, recorder.heldFrames))
    }

    @Test
    fun `Listen during a take speaks only after the microphone closed`() = runTest {
        val viewModel: LessonWordsViewModel = recordingWithQueuePaused()

        tap(viewModel, LessonWordsIntent.ListenTapped)

        assertEquals(listOf(emptyList(), listOf(homeLines)), saidBeforeAndAfterQueue())
    }

    @Test
    fun `Listen after Stop speaks only after the microphone closed`() = runTest {
        val viewModel: LessonWordsViewModel = recordingWithQueuePaused()

        tap(viewModel, LessonWordsIntent.StopTapped, LessonWordsIntent.ListenTapped)

        assertEquals(listOf(emptyList(), listOf(homeLines)), saidBeforeAndAfterQueue())
    }

    @Test
    fun `Listen after Next word speaks only after the microphone closed`() = runTest {
        val viewModel: LessonWordsViewModel = recordingWithQueuePaused()

        tap(viewModel, LessonWordsIntent.NextWordTapped, LessonWordsIntent.ListenTapped)

        assertEquals(listOf(emptyList(), listOf(waterLines)), saidBeforeAndAfterQueue())
    }

    @Test
    fun `Listen after a take reached its longest speaks only after the microphone closed`() = runTest {
        val viewModel: LessonWordsViewModel = recordingWithQueuePaused()

        recorder.reachLongest()
        tap(viewModel, LessonWordsIntent.ListenTapped)

        assertEquals(listOf(emptyList(), listOf(homeLines)), saidBeforeAndAfterQueue())
    }

    @Test
    fun `Listen drops a start still pending`() = runTest {
        val viewModel: LessonWordsViewModel = reading()
        recorder.pauseQueue()

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.ListenTapped)
        recorder.resumeQueue()
        runCurrent()

        assertEquals(
            listOf(false, emptySet<String>(), VoiceControlsState.Recorder.Ready),
            listOf(recorder.isRecording, recorder.heldFrames, readingOf(viewModel).voice.recorder),
        )
    }

    @Test
    fun `Listen speaks only after a start still pending was dropped`() = runTest {
        val viewModel: LessonWordsViewModel = reading()
        recorder.pauseQueue()

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.ListenTapped)

        assertEquals(listOf(emptyList(), listOf(homeLines)), saidBeforeAndAfterQueue())
    }

    @Test
    fun `Stop before the microphone closed drops the voice Listen asked for`() = runTest {
        val viewModel: LessonWordsViewModel = recordingWithQueuePaused()

        tap(viewModel, LessonWordsIntent.ListenTapped, LessonWordsIntent.StopTapped)

        assertEquals(listOf(emptyList<List<String>>(), emptyList()), saidBeforeAndAfterQueue())
    }

    @Test
    fun `Next word before the microphone closed drops the voice Listen asked for`() = runTest {
        val viewModel: LessonWordsViewModel = recordingWithQueuePaused()

        tap(viewModel, LessonWordsIntent.ListenTapped, LessonWordsIntent.NextWordTapped)

        assertEquals(listOf(emptyList<List<String>>(), emptyList()), saidBeforeAndAfterQueue())
    }

    @Test
    fun `hiding the screen before the microphone closed drops the voice Listen asked for`() = runTest {
        val viewModel: LessonWordsViewModel = recordingWithQueuePaused()

        tap(viewModel, LessonWordsIntent.ListenTapped, LessonWordsIntent.ScreenHidden)

        assertEquals(listOf(emptyList<List<String>>(), emptyList()), saidBeforeAndAfterQueue())
    }

    @Test
    fun `Record before the microphone closed drops the voice Listen asked for`() = runTest {
        val viewModel: LessonWordsViewModel = reading()
        recorder.pauseQueue()

        tap(
            viewModel,
            LessonWordsIntent.RecordTapped,
            LessonWordsIntent.ListenTapped,
            LessonWordsIntent.RecordTapped,
        )

        assertEquals(listOf(emptyList<List<String>>(), emptyList()), saidBeforeAndAfterQueue())
    }

    @Test
    fun `Listen speaks when the take it ended heard nothing`() = runTest {
        recorder.hold(FakePhoneRecorder.Microphone.Silent)
        val viewModel: LessonWordsViewModel = reading()

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.ListenTapped)

        assertEquals(listOf(homeLines), voice.said)
    }

    @Test
    fun `Listen speaks after a take that failed to start`() = runTest {
        recorder.hold(FakePhoneRecorder.Microphone.Busy)
        val viewModel: LessonWordsViewModel = reading()

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.ListenTapped)

        assertEquals(listOf(homeLines), voice.said)
    }

    @Test
    fun `a blocked Listen leaves the take recording`() = runTest {
        voice.hold(canSpeak = false)
        val viewModel: LessonWordsViewModel = reading()

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.ListenTapped)

        assertTrue("the take ended", recorder.isRecording)
    }
}
