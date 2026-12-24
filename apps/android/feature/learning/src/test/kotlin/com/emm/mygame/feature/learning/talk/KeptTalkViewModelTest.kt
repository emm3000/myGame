package com.emm.mygame.feature.learning.talk

import androidx.lifecycle.ViewModelStore
import app.cash.turbine.test
import com.emm.mygame.core.model.learning.talk.TalkPlace
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.model.voice.TakeName
import com.emm.mygame.core.testing.FakeFinishedTalks
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakeTalkTakes
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.core.testing.TestClock
import com.emm.mygame.feature.learning.talk.TalkUiState.LostTake
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class KeptTalkViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)

    private val takes: FakeTalkTakes = FakeTalkTakes(recorder)

    private val talks: FakeFinishedTalks = FakeFinishedTalks()

    private val lastMonth: Instant = Instant.parse("2026-11-24T09:00:00Z")

    private val openedAt: Instant = Instant.parse("2026-12-28T09:00:00Z")

    private val screen: ViewModelStore = ViewModelStore()

    private val keptOfDaily: Set<TakeName.OfKeptTalk> = setOf(
        TakeName.OfKeptTalk(TalkTask.DailyUpdate, TalkPlace.First),
        TakeName.OfKeptTalk(TalkTask.DailyUpdate, TalkPlace.Last),
    )

    @Test
    fun `leaving the end keeps the first take and the last, and no second`() = runTest {
        finished()

        screen.clear()

        assertEquals(emptySet<TakeName>() to keptOfDaily, recorder.heldTalkTakes to recorder.heldKeptTakes)
    }

    @Test
    fun `a talk left before its end leaves the kept one, still offered`() = runTest {
        takes.holdKept(TalkTask.DailyUpdate, lastMonth)
        val viewModel: TalkViewModel = opened()
        repeat(2) { keepTake(viewModel) }

        screen.clear()

        assertEquals(emptySet<TakeName>() to keptOfDaily, recorder.heldTalkTakes to recorder.heldKeptTakes)
        assertEquals(lastMonth, takingOf(opened()).last?.finishedAt)
    }

    @Test
    fun `a finished talk that the phone could not keep asks for its last take again, and counts nothing`() = runTest {
        takes.canKeep = false

        val viewModel: TalkViewModel = finished()

        assertEquals(TalkPlace.Last to LostTake.Cut, takingOf(viewModel).let { it.place to it.lost })
        assertEquals(emptyList<Any>(), talks.finished)
    }

    @Test
    fun `a last take said again after the phone could not keep the talk ends it`() = runTest {
        takes.canKeep = false
        val viewModel: TalkViewModel = finished()
        takes.canKeep = true

        keepTake(viewModel)

        assertEquals(1 to keptOfDaily, talks.finished.size to recorder.heldKeptTakes)
    }

    @Test
    fun `the link to the last talk opens its end over its two takes`() = runTest {
        takes.holdKept(TalkTask.DailyUpdate, lastMonth)
        val viewModel: TalkViewModel = opened()

        viewModel.onIntent(TalkIntent.LastTalkTapped)
        val ended: TalkUiState.Ended = endedOf(viewModel)
        listOf(TalkPlace.First, TalkPlace.Last).forEach { viewModel.onIntent(TalkIntent.PlayTapped(it)) }

        assertEquals(57.seconds to 28.seconds, ended.firstLength to ended.lastLength)
        assertEquals(listOf(1, 2), recorder.played)
    }

    @Test
    fun `hearing the last talk again counts no talk`() = runTest {
        takes.holdKept(TalkTask.DailyUpdate, lastMonth)

        opened().onIntent(TalkIntent.LastTalkTapped)

        assertEquals(emptyList<Any>(), talks.finished)
    }

    @Test
    fun `a task whose kept talk lacks a take offers no link`() = runTest {
        takes.holdKept(TalkTask.DailyUpdate, lastMonth, places = listOf(TalkPlace.First))
        val viewModel: TalkViewModel = opened()

        viewModel.onIntent(TalkIntent.LastTalkTapped)

        assertEquals(null, takingOf(viewModel).last)
    }

    @Test
    fun `a picked task offers its own last talk, or none`() = runTest {
        takes.holdKept(TalkTask.Bug, lastMonth)
        val viewModel: TalkViewModel = opened()

        val offered: List<Instant?> = listOf(TalkTask.Bug, TalkTask.Help).map { task: TalkTask ->
            viewModel.onIntent(TalkIntent.TaskTapped(task))
            takingOf(viewModel).last?.finishedAt
        }

        assertEquals(listOf(lastMonth, null), offered)
    }

    @Test
    fun `a take that starts before the last talk opens goes on`() = runTest {
        takes.holdKept(TalkTask.DailyUpdate, lastMonth)
        val viewModel: TalkViewModel = opened()
        recorder.pauseQueue()
        viewModel.onIntent(TalkIntent.RecordTapped)

        viewModel.onIntent(TalkIntent.LastTalkTapped)
        recorder.resumeQueue()
        runCurrent()

        assertTrue("the take did not go on", takingOf(viewModel).isRecording)
    }

    @Test
    fun `Delete both asks first and deletes nothing yet`() = runTest {
        val viewModel: TalkViewModel = finished()

        viewModel.onIntent(TalkIntent.DeleteTapped)

        assertEquals(true to keptOfDaily, endedOf(viewModel).isAskingToDelete to recorder.heldKeptTakes)
    }

    @Test
    fun `Keep them takes the question away and deletes nothing`() = runTest {
        val viewModel: TalkViewModel = finished()
        viewModel.onIntent(TalkIntent.DeleteTapped)
        val isAsked: Boolean = endedOf(viewModel).isAskingToDelete

        viewModel.onIntent(TalkIntent.KeepTapped)

        assertEquals(
            listOf(true, false, keptOfDaily),
            listOf(isAsked, endedOf(viewModel).isAskingToDelete, recorder.heldKeptTakes),
        )
    }

    @Test
    fun `Delete deletes both, leaves the talk and does not lower the count`() = runTest {
        val viewModel: TalkViewModel = finished()
        viewModel.onIntent(TalkIntent.DeleteTapped)

        viewModel.effects.test {
            viewModel.onIntent(TalkIntent.DeleteConfirmed)

            assertEquals(TalkEffect.Left, awaitItem())
        }
        assertEquals(emptySet<TakeName>() to 1, recorder.heldKeptTakes to talks.finished.size)
    }

    @Test
    fun `leaving the last talk stops the take that plays`() = runTest {
        takes.holdKept(TalkTask.DailyUpdate, lastMonth)
        val viewModel: TalkViewModel = opened()
        viewModel.onIntent(TalkIntent.LastTalkTapped)
        viewModel.onIntent(TalkIntent.PlayTapped(TalkPlace.First))
        val isPlaying: Boolean = recorder.isPlaying

        screen.clear()

        assertTrue("nothing played", isPlaying)
        assertFalse("the take still plays", recorder.isPlaying)
    }

    private fun TestScope.opened(): TalkViewModel {
        val viewModel = TalkViewModel(talks, recorder, takes, TestClock(testScheduler, openedAt))
        screen.put("talk", viewModel)
        viewModel.onIntent(TalkIntent.ScreenShown)
        return viewModel
    }

    private fun TestScope.finished(): TalkViewModel {
        val viewModel: TalkViewModel = opened()
        repeat(TalkPlace.entries.size) { keepTake(viewModel) }
        return viewModel
    }

    private fun keepTake(viewModel: TalkViewModel) {
        recorder.hear(20.seconds)
        viewModel.onIntent(TalkIntent.RecordTapped)
        viewModel.onIntent(TalkIntent.StopTapped)
    }

    private fun takingOf(viewModel: TalkViewModel): TalkUiState.Taking = viewModel.state.value as TalkUiState.Taking

    private fun endedOf(viewModel: TalkViewModel): TalkUiState.Ended = viewModel.state.value as TalkUiState.Ended
}
