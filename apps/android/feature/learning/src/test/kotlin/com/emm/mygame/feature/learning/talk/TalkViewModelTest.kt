package com.emm.mygame.feature.learning.talk

import androidx.lifecycle.ViewModelStore
import app.cash.turbine.test
import com.emm.mygame.core.model.learning.talk.TalkPlace
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.model.voice.TakeName
import com.emm.mygame.core.testing.FakeFinishedTalks
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.core.testing.TestClock
import com.emm.mygame.core.ui.voice.VoiceControlsState.Recorder
import com.emm.mygame.feature.learning.talk.TalkUiState.LostTake
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class TalkViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)

    private val talks: FakeFinishedTalks = FakeFinishedTalks()

    private val openedAt: Instant = Instant.parse("2026-12-28T09:00:00Z")

    private val screen: ViewModelStore = ViewModelStore()

    private val firstOfDaily: TakeName.OfTalk = TakeName.OfTalk(TalkTask.DailyUpdate, TalkPlace.First)

    private val lastOfDaily: TakeName.OfTalk = TakeName.OfTalk(TalkTask.DailyUpdate, TalkPlace.Last)

    @Test
    fun `a talk opens on the task after the last finished one, ready to record`() = runTest {
        talks.add(TalkTask.Bug, openedAt)

        val taking: TalkUiState.Taking = takingOf(opened())

        assertEquals(
            listOf(TalkTask.Help, TalkPlace.First, Recorder.Ready),
            listOf(taking.task, taking.place, taking.recorder),
        )
    }

    @Test
    fun `nothing records however long the learner thinks`() = runTest {
        opened()

        advanceTimeBy(300.seconds)

        assertEquals(0, recorder.takeCount)
    }

    @Test
    fun `opening a talk deletes the takes of a dead one, never a frame's`() = runTest {
        recorder.holdTake("This is my home.")
        recorder.holdTake(TakeName.OfTalk(TalkTask.Bug, TalkPlace.Second))

        opened()

        assertEquals(
            setOf("This is my home.") to emptySet<TakeName.OfTalk>(),
            recorder.heldFrames to recorder.heldTalkTakes,
        )
    }

    @Test
    fun `the three takes last at most 60, 45 and 30 seconds`() = runTest {
        val viewModel: TalkViewModel = opened()

        repeat(3) { keepTake(viewModel) }

        assertEquals(listOf(60.seconds, 45.seconds, 30.seconds), recorder.longests)
    }

    @Test
    fun `the time left is counted down while a take records`() = runTest {
        val viewModel: TalkViewModel = opened()
        viewModel.onIntent(TalkIntent.RecordTapped)

        advanceTimeBy(20.seconds)
        runCurrent()

        assertEquals(Recorder.Recording(40.seconds), takingOf(viewModel).recorder)
    }

    @Test
    fun `Stop keeps the take, opens the next step and records nothing by itself`() = runTest {
        val viewModel: TalkViewModel = opened()

        keepTake(viewModel)

        assertEquals(TalkPlace.Second, takingOf(viewModel).place)
        assertFalse("the second take started alone", recorder.isRecording)
    }

    @Test
    fun `the longest keeps the take and opens the next step`() = runTest {
        val viewModel: TalkViewModel = opened()
        viewModel.onIntent(TalkIntent.RecordTapped)

        recorder.reachLongest()

        assertEquals(setOf(firstOfDaily) to TalkPlace.Second, recorder.heldTalkTakes to takingOf(viewModel).place)
    }

    @Test
    fun `a count that reaches zero does not end a take the recorder still records`() = runTest {
        val viewModel: TalkViewModel = opened()
        viewModel.onIntent(TalkIntent.RecordTapped)

        advanceTimeBy(70.seconds)
        runCurrent()

        assertTrue("the count ended the take", recorder.isRecording)
        assertEquals(Recorder.Recording(Duration.ZERO), takingOf(viewModel).recorder)
    }

    @Test
    fun `a take under 10 seconds of sound is not kept, and the same step says so`() = runTest {
        val viewModel: TalkViewModel = opened()

        keepTake(viewModel, heard = 9_900.milliseconds)

        assertEquals(emptySet<TakeName.OfTalk>(), recorder.heldTalkTakes)
        assertEquals(TalkPlace.First to LostTake.TooShort, takingOf(viewModel).let { it.place to it.lost })
    }

    @Test
    fun `a take of 10 seconds of sound is kept`() = runTest {
        val viewModel: TalkViewModel = opened()

        keepTake(viewModel, heard = 10.seconds)

        assertEquals(TalkPlace.Second, takingOf(viewModel).place)
    }

    @Test
    fun `leaving the app cuts the take, and the same step says so`() = runTest {
        val viewModel: TalkViewModel = opened()
        keepTake(viewModel)
        viewModel.onIntent(TalkIntent.RecordTapped)

        viewModel.onIntent(TalkIntent.ScreenHidden)

        assertEquals(false to setOf(firstOfDaily), recorder.isRecording to recorder.heldTalkTakes)
        assertEquals(
            listOf(TalkPlace.Second, LostTake.Cut, Recorder.Ready),
            takingOf(viewModel).let { listOf(it.place, it.lost, it.recorder) },
        )
    }

    @Test
    fun `leaving the app while a take starts cuts it too`() = runTest {
        val viewModel: TalkViewModel = opened()
        recorder.pauseQueue()
        viewModel.onIntent(TalkIntent.RecordTapped)

        viewModel.onIntent(TalkIntent.ScreenHidden)
        recorder.resumeQueue()
        runCurrent()

        assertEquals(false to LostTake.Cut, recorder.isRecording to takingOf(viewModel).lost)
    }

    @Test
    fun `leaving the app with no take running loses nothing`() = runTest {
        val viewModel: TalkViewModel = opened()
        keepTake(viewModel)

        viewModel.onIntent(TalkIntent.ScreenHidden)

        assertEquals(null, takingOf(viewModel).lost)
    }

    @Test
    fun `a take the recorder did not keep is cut`() = runTest {
        val viewModel: TalkViewModel = opened()
        recorder.hold(FakePhoneRecorder.Microphone.Silent)

        keepTake(viewModel)

        assertEquals(TalkPlace.First to LostTake.Cut, takingOf(viewModel).let { it.place to it.lost })
    }

    @Test
    fun `a take whose recorder fails is cut`() = runTest {
        val viewModel: TalkViewModel = opened()
        viewModel.onIntent(TalkIntent.RecordTapped)

        recorder.fail()

        assertEquals(LostTake.Cut to Recorder.Ready, takingOf(viewModel).let { it.lost to it.recorder })
    }

    @Test
    fun `the next take takes the line of the lost one away`() = runTest {
        val viewModel: TalkViewModel = opened()
        keepTake(viewModel, heard = 2.seconds)

        viewModel.onIntent(TalkIntent.RecordTapped)

        assertEquals(null, takingOf(viewModel).lost)
    }

    @Test
    fun `after a yes to the microphone nothing records until another tap`() = runTest {
        recorder.allow(false)
        val viewModel: TalkViewModel = opened()
        viewModel.effects.test {
            viewModel.onIntent(TalkIntent.RecordTapped)
            assertEquals(TalkEffect.AskToRecord, awaitItem())
        }

        recorder.allow(true)
        viewModel.onIntent(TalkIntent.RecordAnswered(isGranted = true))
        val countAfterYes: Int = recorder.takeCount
        viewModel.onIntent(TalkIntent.RecordTapped)

        assertEquals(listOf(0, 1), listOf(countAfterYes, recorder.takeCount))
    }

    @Test
    fun `after a no the control is denied until the phone's settings allow it`() = runTest {
        recorder.allow(false)
        val viewModel: TalkViewModel = opened()
        viewModel.onIntent(TalkIntent.RecordTapped)
        viewModel.onIntent(TalkIntent.RecordAnswered(isGranted = false))
        val afterNo: Recorder = takingOf(viewModel).recorder

        viewModel.onIntent(TalkIntent.ScreenHidden)
        recorder.allow(true)
        viewModel.onIntent(TalkIntent.ScreenShown)

        assertEquals(listOf(Recorder.Denied, Recorder.Ready), listOf(afterNo, takingOf(viewModel).recorder))
    }

    @Test
    fun `closing with no kept take leaves at once, a running one included`() = runTest {
        val viewModel: TalkViewModel = opened()
        viewModel.onIntent(TalkIntent.RecordTapped)

        viewModel.effects.test {
            viewModel.onIntent(TalkIntent.CloseTapped)

            assertEquals(TalkEffect.Left, awaitItem())
        }
    }

    @Test
    fun `closing after a kept take asks once while the running take goes on`() = runTest {
        val viewModel: TalkViewModel = opened()
        keepTake(viewModel)
        viewModel.onIntent(TalkIntent.RecordTapped)

        viewModel.effects.test {
            viewModel.onIntent(TalkIntent.CloseTapped)

            expectNoEvents()
            assertTrue("no question", takingOf(viewModel).isAskingToLeave)
            assertTrue("the take stopped", recorder.isRecording)

            viewModel.onIntent(TalkIntent.LeaveTapped)
            assertEquals(TalkEffect.Left, awaitItem())
        }
    }

    @Test
    fun `Stay takes the question away and keeps the takes`() = runTest {
        val viewModel: TalkViewModel = opened()
        keepTake(viewModel)
        viewModel.onIntent(TalkIntent.CloseTapped)

        viewModel.onIntent(TalkIntent.StayTapped)

        assertEquals(false to setOf(firstOfDaily), takingOf(viewModel).isAskingToLeave to recorder.heldTalkTakes)
    }

    @Test
    fun `a talk left before its end deletes its takes and counts nothing`() = runTest {
        val viewModel: TalkViewModel = opened()
        keepTake(viewModel)
        viewModel.onIntent(TalkIntent.RecordTapped)

        screen.clear()

        assertEquals(
            listOf(false, emptySet<TakeName.OfTalk>(), emptyList<Any>()),
            listOf(recorder.isRecording, recorder.heldTalkTakes, talks.finished),
        )
    }

    @Test
    fun `the third kept take ends the talk with the lengths of the first and the last`() = runTest {
        val ended: TalkUiState.Ended = endedOf(finished())

        assertEquals(58.seconds to 24.seconds, ended.firstLength to ended.lastLength)
    }

    @Test
    fun `reaching the end stores the task and its instant, once`() = runTest {
        finished()

        assertEquals(listOf(TalkTask.DailyUpdate to openedAt), talks.finished)
    }

    @Test
    fun `the end holds the first take and the last, and no second`() = runTest {
        finished()

        assertEquals(setOf(firstOfDaily, lastOfDaily), recorder.heldTalkTakes)
    }

    @Test
    fun `leaving the end deletes its takes and keeps the count`() = runTest {
        val viewModel: TalkViewModel = finished()
        viewModel.effects.test {
            viewModel.onIntent(TalkIntent.CloseTapped)
            assertEquals(TalkEffect.Left, awaitItem())
        }

        screen.clear()

        assertEquals(emptySet<TakeName.OfTalk>() to 1, recorder.heldTalkTakes to talks.finished.size)
    }

    @Test
    fun `the end plays one take at a time`() = runTest {
        val viewModel: TalkViewModel = finished()

        viewModel.onIntent(TalkIntent.PlayTapped(TalkPlace.First))
        val firstSounding: TalkPlace? = endedOf(viewModel).sounding
        viewModel.onIntent(TalkIntent.PlayTapped(TalkPlace.Last))

        assertEquals(listOf(1, 3), recorder.played)
        assertEquals(listOf(TalkPlace.First, TalkPlace.Last), listOf(firstSounding, endedOf(viewModel).sounding))
    }

    @Test
    fun `a second tap stops the take that plays`() = runTest {
        val viewModel: TalkViewModel = finished()
        repeat(2) { viewModel.onIntent(TalkIntent.PlayTapped(TalkPlace.First)) }

        assertEquals(false to null, recorder.isPlaying to endedOf(viewModel).sounding)
    }

    @Test
    fun `leaving the app stops the take that plays`() = runTest {
        val viewModel: TalkViewModel = finished()
        viewModel.onIntent(TalkIntent.PlayTapped(TalkPlace.Last))

        viewModel.onIntent(TalkIntent.ScreenHidden)

        assertFalse("the take still plays", recorder.isPlaying)
    }

    private fun TestScope.opened(): TalkViewModel {
        val viewModel = TalkViewModel(talks, recorder, TestClock(testScheduler, openedAt))
        screen.put("talk", viewModel)
        viewModel.onIntent(TalkIntent.ScreenShown)
        return viewModel
    }

    private fun TestScope.finished(): TalkViewModel {
        val viewModel: TalkViewModel = opened()
        listOf(58.seconds, 44.seconds, 24.seconds).forEach { heard: Duration -> keepTake(viewModel, heard) }
        return viewModel
    }

    private fun keepTake(viewModel: TalkViewModel, heard: Duration = 20.seconds) {
        recorder.hear(heard)
        viewModel.onIntent(TalkIntent.RecordTapped)
        viewModel.onIntent(TalkIntent.StopTapped)
    }

    private fun takingOf(viewModel: TalkViewModel): TalkUiState.Taking = viewModel.state.value as TalkUiState.Taking

    private fun endedOf(viewModel: TalkViewModel): TalkUiState.Ended = viewModel.state.value as TalkUiState.Ended
}
