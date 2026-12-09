package com.emm.mygame.feature.school.words

import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.model.voice.PhoneSound
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.FakeTownRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.feature.school.lessonOf
import com.emm.mygame.feature.school.townOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LessonWordsPlayDuringTakeTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule()

    private val towns: FakeTownRepository = FakeTownRepository()

    private val learning: FakeLearningRepository = FakeLearningRepository()

    private val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)

    private val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)

    private val microphone: MicrophoneSeenAtPlay = MicrophoneSeenAtPlay(recorder)

    private val town: TownSnapshot = townOf(lessons = listOf(lessonOf(readings = listOf(homeWord, waterWord))))

    private fun TestScope.readingWith(recorder: PhoneRecorder): LessonWordsViewModel =
        lessonWordsReadingFrom(towns, learning, town, voice = voice, recorder = recorder)

    private fun TestScope.recordingOverHeldTake(phone: PhoneRecorder = microphone): LessonWordsViewModel {
        recorder.holdTake("This is my home.")
        val viewModel: LessonWordsViewModel = readingWith(phone)
        tap(viewModel, LessonWordsIntent.RecordTapped)
        return viewModel
    }

    private fun TestScope.recordingWithQueuePaused(): LessonWordsViewModel {
        val viewModel: LessonWordsViewModel = recordingOverHeldTake()
        recorder.pauseQueue()
        return viewModel
    }

    private fun TestScope.answerQueue() {
        recorder.resumeQueue()
        runCurrent()
    }

    private fun TestScope.tap(viewModel: LessonWordsViewModel, vararg intents: LessonWordsIntent) {
        intents.forEach(viewModel::onIntent)
        runCurrent()
    }

    @Test
    fun `Play yours during a take keeps it`() = runTest {
        val viewModel: LessonWordsViewModel = recordingOverHeldTake()

        tap(viewModel, LessonWordsIntent.PlayTakeTapped)
        recorder.finishPlaying()
        tap(viewModel, LessonWordsIntent.PlayTakeTapped)

        assertEquals(listOf(false, 2), listOf(recorder.isRecording, recorder.played.lastOrNull()))
    }

    @Test
    fun `Play yours during a take plays the new take`() = runTest {
        val viewModel: LessonWordsViewModel = recordingOverHeldTake()

        tap(viewModel, LessonWordsIntent.PlayTakeTapped)

        assertEquals(listOf(2), recorder.played)
    }

    @Test
    fun `Play yours during a take that was not kept plays the older one`() = runTest {
        recorder.hold(FakePhoneRecorder.Microphone.Silent)
        val viewModel: LessonWordsViewModel = recordingOverHeldTake()

        tap(viewModel, LessonWordsIntent.PlayTakeTapped)

        assertEquals(listOf(1), recorder.played)
    }

    @Test
    fun `Play yours during a take plays only after the microphone closed`() = runTest {
        val viewModel: LessonWordsViewModel = recordingWithQueuePaused()

        tap(viewModel, LessonWordsIntent.PlayTakeTapped)
        answerQueue()

        assertEquals(listOf(false), microphone.wasOpenAtPlays)
    }

    @Test
    fun `Play yours after Stop plays only after the microphone closed`() = runTest {
        val viewModel: LessonWordsViewModel = recordingWithQueuePaused()

        tap(viewModel, LessonWordsIntent.StopTapped, LessonWordsIntent.PlayTakeTapped)
        answerQueue()

        assertEquals(listOf(false), microphone.wasOpenAtPlays)
    }

    @Test
    fun `Next word before the microphone closed drops the take Play yours asked for`() = runTest {
        val viewModel: LessonWordsViewModel = recordingWithQueuePaused()

        tap(viewModel, LessonWordsIntent.PlayTakeTapped, LessonWordsIntent.NextWordTapped)
        answerQueue()

        assertEquals(emptyList<Int>(), recorder.played)
    }

    @Test
    fun `hiding the screen before the microphone closed drops the take Play yours asked for`() = runTest {
        val viewModel: LessonWordsViewModel = recordingWithQueuePaused()

        tap(viewModel, LessonWordsIntent.PlayTakeTapped, LessonWordsIntent.ScreenHidden)
        answerQueue()

        assertEquals(emptyList<Int>(), recorder.played)
    }

    @Test
    fun `Listen before the microphone closed drops the take Play yours asked for`() = runTest {
        val viewModel: LessonWordsViewModel = recordingWithQueuePaused()

        tap(viewModel, LessonWordsIntent.PlayTakeTapped, LessonWordsIntent.ListenTapped)
        answerQueue()

        assertEquals(emptyList<Int>(), recorder.played)
    }

    @Test
    fun `Record, drawn as Stop until the microphone closed, drops the take Play yours asked for`() = runTest {
        val viewModel: LessonWordsViewModel = recordingWithQueuePaused()

        tap(viewModel, LessonWordsIntent.PlayTakeTapped, LessonWordsIntent.StopTapped)
        answerQueue()

        assertEquals(emptyList<Int>(), recorder.played)
    }

    @Test
    fun `Record, ready again before the microphone closed, drops the take Play yours asked for`() = runTest {
        val lateClosing = LateClosingRecorder(recorder)
        val viewModel: LessonWordsViewModel = recordingOverHeldTake(lateClosing)

        tap(viewModel, LessonWordsIntent.PlayTakeTapped)
        tap(viewModel, LessonWordsIntent.RecordTapped)
        lateClosing.close()
        runCurrent()

        assertEquals(listOf(true, emptyList<Int>()), listOf(recorder.isRecording, recorder.played))
    }

    @Test
    fun `Play yours before a first take was kept leaves it recording`() = runTest {
        val viewModel: LessonWordsViewModel = readingWith(microphone)

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.PlayTakeTapped)

        assertTrue("the take ended", recorder.isRecording)
    }
}

private class MicrophoneSeenAtPlay(private val recorder: FakePhoneRecorder) : PhoneRecorder by recorder {

    private val _wasOpenAtPlays: MutableList<Boolean> = mutableListOf()

    val wasOpenAtPlays: List<Boolean>
        get() = _wasOpenAtPlays.toList()

    override fun play(frame: String): PhoneSound {
        _wasOpenAtPlays += recorder.isRecording
        return recorder.play(frame)
    }
}

private class LateClosingRecorder(private val recorder: FakePhoneRecorder) : PhoneRecorder by recorder {

    private val closed: CompletableDeferred<Unit> = CompletableDeferred()

    fun close() {
        closed.complete(Unit)
    }

    override suspend fun dropTake() {
        closed.await()
        recorder.dropTake()
    }
}
