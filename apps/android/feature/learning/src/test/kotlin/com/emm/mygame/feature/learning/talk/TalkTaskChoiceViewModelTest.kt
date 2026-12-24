package com.emm.mygame.feature.learning.talk

import androidx.lifecycle.ViewModelStore
import com.emm.mygame.core.model.learning.talk.TalkPlace
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.model.voice.TakeName
import com.emm.mygame.core.testing.FakeFinishedTalks
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakeTalkTakes
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.core.testing.TestClock
import com.emm.mygame.core.ui.voice.VoiceControlsState.Recorder
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class TalkTaskChoiceViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)

    private val takes: FakeTalkTakes = FakeTalkTakes(recorder)

    private val talks: FakeFinishedTalks = FakeFinishedTalks()

    private val openedAt: Instant = Instant.parse("2026-12-28T09:00:00Z")

    private val screen: ViewModelStore = ViewModelStore()

    @Test
    fun `the link opens the tasks, and a second tap closes them`() = runTest {
        val viewModel: TalkViewModel = opened()

        val isPicking: List<Boolean> = List(2) {
            viewModel.onIntent(TalkIntent.SomethingElseTapped)
            takingOf(viewModel).isPickingTask
        }

        assertEquals(listOf(true, false), isPicking)
    }

    @Test
    fun `picking a task opens it before take 1, ready to record, and closes the tasks`() = runTest {
        val viewModel: TalkViewModel = opened()

        pick(viewModel, TalkTask.Yourself)

        val taking: TalkUiState.Taking = takingOf(viewModel)
        assertEquals(
            listOf(TalkTask.Yourself, true, Recorder.Ready, false),
            listOf(taking.task, taking.isBeforeFirstTake, taking.recorder, taking.isPickingTask),
        )
    }

    @Test
    fun `picking a task records nothing by itself`() = runTest {
        pick(opened(), TalkTask.Yourself)

        assertEquals(0, recorder.takeCount)
    }

    @Test
    fun `a picked task's takes are kept under its own name`() = runTest {
        val viewModel: TalkViewModel = opened()
        pick(viewModel, TalkTask.Yourself)

        keepTake(viewModel)

        assertEquals(setOf(TakeName.OfTalk(TalkTask.Yourself, TalkPlace.First)), recorder.heldTalkTakes)
    }

    @Test
    fun `picking a task takes the line of a lost take away`() = runTest {
        val viewModel: TalkViewModel = opened()
        keepTake(viewModel, heard = 2.seconds)

        pick(viewModel, TalkTask.Yourself)

        assertEquals(TalkTask.Yourself to null, takingOf(viewModel).let { it.task to it.lost })
    }

    @Test
    fun `Record closes the tasks, so a take that is not kept does not open them again`() = runTest {
        val viewModel: TalkViewModel = opened()
        viewModel.onIntent(TalkIntent.SomethingElseTapped)

        keepTake(viewModel, heard = 2.seconds)

        assertEquals(true to false, takingOf(viewModel).let { it.isBeforeFirstTake to it.isPickingTask })
    }

    @Test
    fun `a task tapped while a take starts changes nothing`() = runTest {
        val viewModel: TalkViewModel = opened()
        recorder.pauseQueue()
        viewModel.onIntent(TalkIntent.RecordTapped)

        pick(viewModel, TalkTask.Yourself)
        recorder.resumeQueue()
        runCurrent()

        assertEquals(TalkTask.DailyUpdate to false, takingOf(viewModel).let { it.task to it.isPickingTask })
    }

    @Test
    fun `a task tapped once a take is kept changes nothing`() = runTest {
        val viewModel: TalkViewModel = opened()
        keepTake(viewModel)

        pick(viewModel, TalkTask.Yourself)

        assertEquals(TalkTask.DailyUpdate to false, takingOf(viewModel).let { it.task to it.isPickingTask })
    }

    @Test
    fun `the next talk is the task after the last finished one, a picked one included`() = runTest {
        val viewModel: TalkViewModel = opened()
        pick(viewModel, TalkTask.Change)
        repeat(3) { keepTake(viewModel) }
        screen.clear()

        assertEquals(TalkTask.Yourself, takingOf(opened()).task)
    }

    @Test
    fun `picking a task without finishing it leaves the next talk as it was`() = runTest {
        val viewModel: TalkViewModel = opened()
        pick(viewModel, TalkTask.Change)
        repeat(2) { keepTake(viewModel) }
        val leftOn: TalkTask = takingOf(viewModel).task
        screen.clear()

        assertEquals(TalkTask.Change to TalkTask.DailyUpdate, leftOn to takingOf(opened()).task)
    }

    private fun TestScope.opened(): TalkViewModel {
        val viewModel = TalkViewModel(talks, recorder, takes, TestClock(testScheduler, openedAt))
        screen.put("talk", viewModel)
        viewModel.onIntent(TalkIntent.ScreenShown)
        return viewModel
    }

    private fun pick(viewModel: TalkViewModel, task: TalkTask) {
        viewModel.onIntent(TalkIntent.SomethingElseTapped)
        viewModel.onIntent(TalkIntent.TaskTapped(task))
    }

    private fun keepTake(viewModel: TalkViewModel, heard: Duration = 20.seconds) {
        recorder.hear(heard)
        viewModel.onIntent(TalkIntent.RecordTapped)
        viewModel.onIntent(TalkIntent.StopTapped)
    }

    private fun takingOf(viewModel: TalkViewModel): TalkUiState.Taking = viewModel.state.value as TalkUiState.Taking
}
