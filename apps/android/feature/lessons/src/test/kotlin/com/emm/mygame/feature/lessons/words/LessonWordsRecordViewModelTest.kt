package com.emm.mygame.feature.lessons.words

import app.cash.turbine.test
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.model.voice.TakeName
import com.emm.mygame.core.model.voice.TakeStart
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.core.ui.voice.VoiceControlsState
import com.emm.mygame.feature.lessons.learnerLessonOf
import com.emm.mygame.feature.lessons.learnerOf
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LessonWordsRecordViewModelTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val read: LearnerSnapshot =
        learnerOf(lessons = listOf(learnerLessonOf(readings = listOf(homeWord, waterWord))))

    private fun TestScope.readingWith(recorder: FakePhoneRecorder): LessonWordsViewModel =
        lessonWordsOutLoudFrom(learner, read, recorder = recorder)

    private fun TestScope.tap(viewModel: LessonWordsViewModel, vararg intents: LessonWordsIntent) {
        intents.forEach(viewModel::onIntent)
        runCurrent()
    }

    @Test
    fun `Record starts a take`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)
        val viewModel: LessonWordsViewModel = readingWith(recorder)

        tap(viewModel, LessonWordsIntent.RecordTapped)

        assertEquals(
            listOf(true, VoiceControlsState.Recorder.Recording(left = 15.seconds)),
            listOf(recorder.isRecording, outLoudOf(viewModel).voice.recorder),
        )
    }

    @Test
    fun `a frame's take states 15 seconds as its longest`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)

        tap(readingWith(recorder), LessonWordsIntent.RecordTapped)

        assertEquals(listOf(15.seconds), recorder.longests)
    }

    @Test
    fun `Stop ends the take and holds it`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)
        val viewModel: LessonWordsViewModel = readingWith(recorder)

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.StopTapped)

        assertEquals(
            listOf(false, VoiceControlsState.Recorder.Ready, true),
            listOf(recorder.isRecording, outLoudOf(viewModel).voice.recorder, outLoudOf(viewModel).voice.hasTake),
        )
    }

    @Test
    fun `Play yours plays the last take`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)
        val viewModel: LessonWordsViewModel = readingWith(recorder)

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.StopTapped, LessonWordsIntent.PlayTakeTapped)

        assertEquals(listOf(1), recorder.played)
    }

    @Test
    fun `a new take replaces the last one`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)
        val viewModel: LessonWordsViewModel = readingWith(recorder)

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.StopTapped)
        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.StopTapped, LessonWordsIntent.PlayTakeTapped)

        assertEquals(listOf(2), recorder.played)
    }

    @Test
    fun `recording and playing read nothing from the api`() = runTest {
        val viewModel: LessonWordsViewModel = readingWith(FakePhoneRecorder(isAllowed = true))
        val learnerReads: Int = learner.readCount

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.StopTapped, LessonWordsIntent.PlayTakeTapped)

        assertEquals(learnerReads, learner.readCount)
    }

    @Test
    fun `the first Record tap asks for the microphone when the phone has not allowed it`() = runTest {
        val viewModel: LessonWordsViewModel = readingWith(FakePhoneRecorder(isAllowed = false))

        viewModel.effects.test {
            tap(viewModel, LessonWordsIntent.RecordTapped)

            assertEquals(LessonWordsEffect.AskToRecord, awaitItem())
        }
    }

    @Test
    fun `an allowed microphone starts the take the player asked for`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = false)
        val viewModel: LessonWordsViewModel = readingWith(recorder)

        tap(viewModel, LessonWordsIntent.RecordTapped)
        recorder.allow(isAllowed = true)
        tap(viewModel, LessonWordsIntent.RecordAnswered(isGranted = true))

        assertTrue(recorder.isRecording)
    }

    @Test
    fun `a refused permission leaves Record denied`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = false)
        val viewModel: LessonWordsViewModel = readingWith(recorder)

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.RecordAnswered(isGranted = false))

        assertEquals(VoiceControlsState.Recorder.Denied, outLoudOf(viewModel).voice.recorder)
    }

    @Test
    fun `a denied Record records nothing when tapped`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = false)
        val viewModel: LessonWordsViewModel = readingWith(recorder)

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.RecordAnswered(isGranted = false))
        recorder.allow(isAllowed = true)
        tap(viewModel, LessonWordsIntent.RecordTapped)

        assertFalse(recorder.isRecording)
    }

    @Test
    fun `the settings button opens the phone's settings for the app`() = runTest {
        val viewModel: LessonWordsViewModel = readingWith(FakePhoneRecorder(isAllowed = false))

        viewModel.effects.test {
            tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.RecordAnswered(isGranted = false))
            skipItems(1)
            tap(viewModel, LessonWordsIntent.RecordSettingsTapped)

            assertEquals(LessonWordsEffect.OpenRecordSettings, awaitItem())
        }
    }

    @Test
    fun `a microphone allowed in the phone's settings readies Record on return`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = false)
        val viewModel: LessonWordsViewModel = readingWith(recorder)
        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.RecordAnswered(isGranted = false))

        tap(viewModel, LessonWordsIntent.ScreenHidden)
        recorder.allow(isAllowed = true)
        tap(viewModel, LessonWordsIntent.ScreenShown)

        assertEquals(VoiceControlsState.Recorder.Ready, outLoudOf(viewModel).voice.recorder)
    }

    @Test
    fun `hiding the screen while recording ends the take and holds it`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)
        val viewModel: LessonWordsViewModel = readingWith(recorder)

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.ScreenHidden)

        assertEquals(
            listOf(false, VoiceControlsState.Recorder.Ready, true),
            listOf(recorder.isRecording, outLoudOf(viewModel).voice.recorder, outLoudOf(viewModel).voice.hasTake),
        )
    }

    @Test
    fun `the next word stops recording and holds no take for it`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)
        val viewModel: LessonWordsViewModel = readingWith(recorder)

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.NextWordTapped, LessonWordsIntent.SaidTapped)

        assertEquals(
            listOf(false, VoiceControlsState.Recorder.Ready),
            listOf(recorder.isRecording, outLoudOf(viewModel).voice.recorder),
        )
    }

    @Test
    fun `a denied microphone stays denied on the next word`() = runTest {
        val viewModel: LessonWordsViewModel = readingWith(FakePhoneRecorder(isAllowed = false))

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.RecordAnswered(isGranted = false))
        tap(viewModel, LessonWordsIntent.NextWordTapped, LessonWordsIntent.SaidTapped)

        assertEquals(VoiceControlsState.Recorder.Denied, outLoudOf(viewModel).voice.recorder)
    }

    @Test
    fun `the reading draws a take's presence once it is read`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)
        recorder.holdTake("This is my home.")
        recorder.pauseQueue()
        val viewModel: LessonWordsViewModel = readingWith(recorder)
        val hadTakeBeforeRead: Boolean = outLoudOf(viewModel).voice.hasTake

        recorder.resumeQueue()
        runCurrent()

        assertEquals(listOf(false, true), listOf(hadTakeBeforeRead, outLoudOf(viewModel).voice.hasTake))
    }

    @Test
    fun `a take read after Next word draws nothing on the next word`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)
        recorder.holdTake("This is my home.")
        recorder.pauseQueue()
        val viewModel: LessonWordsViewModel = readingWith(recorder)

        tap(viewModel, LessonWordsIntent.NextWordTapped, LessonWordsIntent.SaidTapped)
        recorder.resumeQueue()
        runCurrent()

        assertFalse(outLoudOf(viewModel).voice.hasTake)
    }

    @Test
    fun `a word whose frame holds a take opens with Play yours after Next word`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)
        recorder.holdTake("I drink water.")
        val viewModel: LessonWordsViewModel = readingWith(recorder)

        tap(viewModel, LessonWordsIntent.NextWordTapped, LessonWordsIntent.SaidTapped)

        assertTrue(outLoudOf(viewModel).voice.hasTake)
    }

    @Test
    fun `a word whose frame holds a take opens with Play yours when the lesson is reopened`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)
        val left: LessonWordsViewModel = readingWith(recorder)
        tap(left, LessonWordsIntent.RecordTapped, LessonWordsIntent.StopTapped, LessonWordsIntent.ScreenHidden)

        val reopened: LessonWordsViewModel = readingWith(recorder)

        assertTrue(outLoudOf(reopened).voice.hasTake)
    }

    @Test
    fun `a take belongs to the frame it was recorded on`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)
        val left: LessonWordsViewModel = readingWith(recorder)
        tap(left, LessonWordsIntent.RecordTapped, LessonWordsIntent.NextWordTapped, LessonWordsIntent.SaidTapped)

        val reopened: LessonWordsViewModel = readingWith(recorder)

        assertEquals(listOf(false, true), listOf(outLoudOf(left).voice.hasTake, outLoudOf(reopened).voice.hasTake))
    }

    @Test
    fun `a new take replaces only its own frame's take`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)
        val left: LessonWordsViewModel = readingWith(recorder)
        tap(left, LessonWordsIntent.RecordTapped, LessonWordsIntent.NextWordTapped, LessonWordsIntent.SaidTapped)
        tap(left, LessonWordsIntent.RecordTapped, LessonWordsIntent.StopTapped)
        tap(left, LessonWordsIntent.RecordTapped, LessonWordsIntent.StopTapped, LessonWordsIntent.PlayTakeTapped)
        tap(left, LessonWordsIntent.ScreenHidden)

        val reopened: LessonWordsViewModel = readingWith(recorder)
        tap(reopened, LessonWordsIntent.PlayTakeTapped)

        assertEquals(listOf(3, 1), recorder.played)
    }

    @Test
    fun `a take that fails to start leaves the earlier take playable`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)
        val viewModel: LessonWordsViewModel = readingWith(recorder)
        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.StopTapped)

        recorder.hold(FakePhoneRecorder.Microphone.Busy)
        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.PlayTakeTapped)

        assertEquals(listOf(1), recorder.played)
    }

    @Test
    fun `a take that fails to stop leaves the earlier take playable`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)
        val viewModel: LessonWordsViewModel = readingWith(recorder)
        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.StopTapped)

        recorder.hold(FakePhoneRecorder.Microphone.Silent)
        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.StopTapped, LessonWordsIntent.PlayTakeTapped)

        assertEquals(listOf(1), recorder.played)
    }

    @Test
    fun `a refused microphone leaves the earlier take playable`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = false)
        recorder.holdTake("This is my home.")
        val viewModel: LessonWordsViewModel = readingWith(recorder)

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.RecordAnswered(isGranted = false))
        tap(viewModel, LessonWordsIntent.PlayTakeTapped)

        assertEquals(listOf(1), recorder.played)
    }

    @Test
    fun `a take that reaches its longest ends by itself and is held, as Stop does`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)
        val viewModel: LessonWordsViewModel = readingWith(recorder)
        tap(viewModel, LessonWordsIntent.RecordTapped)

        recorder.reachLongest()

        assertEquals(
            listOf(false, VoiceControlsState.Recorder.Ready, true),
            listOf(recorder.isRecording, outLoudOf(viewModel).voice.recorder, outLoudOf(viewModel).voice.hasTake),
        )
    }

    @Test
    fun `hiding the screen stops the take playing`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)
        val viewModel: LessonWordsViewModel = readingWith(recorder)
        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.StopTapped, LessonWordsIntent.PlayTakeTapped)

        tap(viewModel, LessonWordsIntent.ScreenHidden)

        assertFalse(recorder.isPlaying)
    }

    @Test
    fun `the next word stops the take playing`() = runTest {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)
        val viewModel: LessonWordsViewModel = readingWith(recorder)
        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.StopTapped, LessonWordsIntent.PlayTakeTapped)

        tap(viewModel, LessonWordsIntent.NextWordTapped, LessonWordsIntent.SaidTapped)

        assertFalse(recorder.isPlaying)
    }

    @Test
    fun `a take starts only after the voice stopped when the microphone is already allowed`() = runTest {
        val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)
        val recorder: VoiceHearingRecorder = VoiceHearingRecorder(voice, FakePhoneRecorder(isAllowed = true))
        val viewModel: LessonWordsViewModel =
            lessonWordsOutLoudFrom(learner, read, voice = voice, recorder = recorder)

        tap(viewModel, LessonWordsIntent.ListenTapped, LessonWordsIntent.RecordTapped)

        assertEquals(listOf(false), recorder.voiceHeardAtStarts)
    }

    @Test
    fun `a take starts only after the voice stopped when the microphone was just granted`() = runTest {
        val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)
        val recorder: VoiceHearingRecorder = VoiceHearingRecorder(voice, FakePhoneRecorder(isAllowed = false))
        val viewModel: LessonWordsViewModel =
            lessonWordsOutLoudFrom(learner, read, voice = voice, recorder = recorder)

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.ListenTapped)
        tap(viewModel, LessonWordsIntent.RecordAnswered(isGranted = true))

        assertEquals(listOf(false), recorder.voiceHeardAtStarts)
    }
}

private class VoiceHearingRecorder(
    private val voice: FakePhoneVoice,
    private val recorder: FakePhoneRecorder,
) : PhoneRecorder by recorder {

    private val _voiceHeardAtStarts: MutableList<Boolean> = mutableListOf()

    val voiceHeardAtStarts: List<Boolean>
        get() = _voiceHeardAtStarts.toList()

    override suspend fun record(take: TakeName, longest: Duration, onEnded: () -> Unit): TakeStart {
        _voiceHeardAtStarts += voice.isSpeaking
        return recorder.record(take, longest, onEnded)
    }
}
