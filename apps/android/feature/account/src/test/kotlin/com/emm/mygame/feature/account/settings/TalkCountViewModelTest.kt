package com.emm.mygame.feature.account.settings

import com.emm.mygame.core.model.learning.talk.TalkPeriod
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.testing.FakeFinishedTalks
import com.emm.mygame.core.testing.MainDispatcherRule
import java.time.LocalDate
import java.time.ZoneId
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class TalkCountViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val talks: FakeFinishedTalks = FakeFinishedTalks()

    private val lateInLima: Instant = Instant.parse("2026-12-28T23:50:00-05:00")

    private fun stateIn(zone: String): TalkCountUiState =
        TalkCountViewModel(talks = talks, zone = { ZoneId.of(zone) }).state.value

    @Test
    fun `the days are those of the phone's zone`() = runTest {
        talks.startPeriod(lateInLima)
        talks.add(TalkTask.Bug, lateInLima)

        assertEquals(
            listOf(LocalDate.of(2026, 12, 28), LocalDate.of(2026, 12, 29)).map(::startedAndFinishedOn),
            listOf(stateIn("America/Lima"), stateIn("Europe/Madrid")),
        )
    }

    @Test
    fun `before the start there is no period to draw`() = runTest {
        assertEquals(TalkCountUiState.Read(period = null), stateIn("America/Lima"))
    }

    @Test
    fun `until the log is read nothing is known`() = runTest {
        talks.holdLog()

        assertEquals(TalkCountUiState.Reading, stateIn("America/Lima"))
    }

    private fun startedAndFinishedOn(day: LocalDate): TalkCountUiState =
        TalkCountUiState.Read(TalkPeriod(firstDay = day, lastDay = day.plusDays(29), finishedOn = listOf(day)))
}
