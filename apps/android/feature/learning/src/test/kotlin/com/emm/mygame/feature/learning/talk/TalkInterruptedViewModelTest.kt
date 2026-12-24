package com.emm.mygame.feature.learning.talk

import com.emm.mygame.core.model.learning.talk.TalkPlace
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.model.voice.TakeName
import com.emm.mygame.core.testing.FakeFinishedTalks
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakeTalkTakes
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.core.testing.TestClock
import com.emm.mygame.core.ui.voice.VoiceControlsState.Recorder
import com.emm.mygame.feature.learning.talk.TalkUiState.LostTake
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class TalkInterruptedViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)

    private val takes: FakeTalkTakes = FakeTalkTakes(recorder)

    private val firstOfDaily: TakeName.OfTalk = TakeName.OfTalk(TalkTask.DailyUpdate, TalkPlace.First)

    private val secondOfDaily: TakeName.OfTalk = TakeName.OfTalk(TalkTask.DailyUpdate, TalkPlace.Second)

    @Test
    fun `a take whose microphone the system silences is cut, and the takes already kept stay`() = runTest {
        val viewModel: TalkViewModel = opened()
        keepTake(viewModel)
        viewModel.onIntent(TalkIntent.RecordTapped)

        silenceForAWhile()

        assertEquals(false to setOf(firstOfDaily), recorder.isRecording to recorder.heldTalkTakes)
        assertEquals(
            listOf(TalkPlace.Second, LostTake.Cut, Recorder.Ready),
            takingOf(viewModel).let { listOf(it.place, it.lost, it.recorder) },
        )
    }

    @Test
    fun `the take after a cut one has its full length`() = runTest {
        val viewModel: TalkViewModel = opened()
        viewModel.onIntent(TalkIntent.RecordTapped)
        silenceForAWhile()

        viewModel.onIntent(TalkIntent.RecordTapped)

        assertEquals(Recorder.Recording(60.seconds) to null, takingOf(viewModel).let { it.recorder to it.lost })
    }

    @Test
    fun `a call that covers the app cuts the take once, silenced before the app is left`() = runTest {
        val viewModel: TalkViewModel = opened()
        viewModel.onIntent(TalkIntent.RecordTapped)
        silenceForAWhile()

        viewModel.onIntent(TalkIntent.ScreenHidden)
        viewModel.onIntent(TalkIntent.ScreenShown)
        keepTake(viewModel)

        assertEquals(setOf(firstOfDaily) to TalkPlace.Second, recorder.heldTalkTakes to takingOf(viewModel).place)
    }

    @Test
    fun `a call that covers the app cuts the take once, left before it is silenced`() = runTest {
        val viewModel: TalkViewModel = opened()
        keepTake(viewModel)
        viewModel.onIntent(TalkIntent.RecordTapped)
        recorder.pauseQueue()
        viewModel.onIntent(TalkIntent.ScreenHidden)

        silenceForAWhile()
        recorder.resumeQueue()
        runCurrent()
        keepTake(viewModel)

        assertEquals(
            setOf(firstOfDaily, secondOfDaily) to TalkPlace.Last,
            recorder.heldTalkTakes to takingOf(viewModel).place,
        )
    }

    @Test
    fun `Record with the microphone taken starts nothing and says who has it`() = runTest {
        val viewModel: TalkViewModel = opened()
        recorder.hold(FakePhoneRecorder.Microphone.Busy)

        viewModel.onIntent(TalkIntent.RecordTapped)

        assertEquals(
            listOf(false, LostTake.MicrophoneBusy, Recorder.Ready),
            takingOf(viewModel).let { listOf(recorder.isRecording, it.lost, it.recorder) },
        )
    }

    @Test
    fun `a take whose file cannot be written blames no other app`() = runTest {
        val viewModel: TalkViewModel = opened()
        recorder.hold(FakePhoneRecorder.Microphone.Unwritable)

        viewModel.onIntent(TalkIntent.RecordTapped)

        assertEquals(LostTake.Cut to Recorder.Ready, takingOf(viewModel).let { it.lost to it.recorder })
    }

    @Test
    fun `a second take whose file finds no room says that there is none`() = runTest {
        val viewModel: TalkViewModel = opened()
        keepTake(viewModel)
        recorder.bytesLeft = 4_999_999
        recorder.hold(FakePhoneRecorder.Microphone.Unwritable)

        viewModel.onIntent(TalkIntent.RecordTapped)

        assertEquals(TalkPlace.Second to LostTake.NoRoom, takingOf(viewModel).let { it.place to it.lost })
    }

    @Test
    fun `a task tapped before a take silenced as it starts is over changes nothing`() = runTest {
        val viewModel: TalkViewModel = opened()
        recorder.endsWhileStarting = true
        viewModel.onIntent(TalkIntent.RecordTapped)

        viewModel.onIntent(TalkIntent.TaskTapped(TalkTask.Yourself))
        recorder.resumeQueue()
        runCurrent()

        assertEquals(TalkTask.DailyUpdate to LostTake.Cut, takingOf(viewModel).let { it.task to it.lost })
    }

    @Test
    fun `a take whose screen is rebuilt and never comes back in sight is cut`() = runTest {
        val viewModel: TalkViewModel = opened()
        viewModel.onIntent(TalkIntent.RecordTapped)

        viewModel.onIntent(TalkIntent.ScreenRebuilding)
        advanceTimeBy(3.seconds)

        assertEquals(false to LostTake.Cut, recorder.isRecording to takingOf(viewModel).lost)
    }

    @Test
    fun `a take whose screen is rebuilt in sight goes on`() = runTest {
        val viewModel: TalkViewModel = opened()
        viewModel.onIntent(TalkIntent.RecordTapped)

        viewModel.onIntent(TalkIntent.ScreenRebuilding)
        viewModel.onIntent(TalkIntent.ScreenShown)
        advanceTimeBy(3.seconds)

        assertEquals(true, recorder.isRecording)
    }

    @Test
    fun `a talk with less than 5 MB free does not start and says that there is no room`() = runTest {
        val viewModel: TalkViewModel = opened()
        recorder.bytesLeft = 4_999_999

        viewModel.onIntent(TalkIntent.RecordTapped)

        assertEquals(
            listOf(false, LostTake.NoRoom, Recorder.Ready),
            takingOf(viewModel).let { listOf(recorder.isRecording, it.lost, it.recorder) },
        )
    }

    @Test
    fun `a talk starts once there is room`() = runTest {
        val viewModel: TalkViewModel = opened()
        recorder.bytesLeft = 4_999_999
        viewModel.onIntent(TalkIntent.RecordTapped)
        recorder.bytesLeft = 5_000_000

        viewModel.onIntent(TalkIntent.RecordTapped)

        assertEquals(true to null, recorder.isRecording to takingOf(viewModel).lost)
    }

    @Test
    fun `a talk that already kept a take goes on with less room`() = runTest {
        val viewModel: TalkViewModel = opened()
        keepTake(viewModel)
        recorder.bytesLeft = 4_999_999

        viewModel.onIntent(TalkIntent.RecordTapped)

        assertEquals(true to null, recorder.isRecording to takingOf(viewModel).lost)
    }

    private fun TestScope.opened(): TalkViewModel {
        val clock = TestClock(testScheduler, Instant.parse("2026-12-28T09:00:00Z"))
        val viewModel = TalkViewModel(FakeFinishedTalks(), recorder, takes, clock)
        viewModel.onIntent(TalkIntent.ScreenShown)
        return viewModel
    }

    private fun silenceForAWhile() {
        recorder.hold(FakePhoneRecorder.Microphone.Silenced)
        recorder.hold(FakePhoneRecorder.Microphone.Hearing)
    }

    private fun keepTake(viewModel: TalkViewModel) {
        recorder.hear(20.seconds)
        viewModel.onIntent(TalkIntent.RecordTapped)
        viewModel.onIntent(TalkIntent.StopTapped)
    }

    private fun takingOf(viewModel: TalkViewModel): TalkUiState.Taking = viewModel.state.value as TalkUiState.Taking
}
