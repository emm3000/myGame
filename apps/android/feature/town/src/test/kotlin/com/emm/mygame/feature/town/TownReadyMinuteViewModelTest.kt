package com.emm.mygame.feature.town

import com.emm.mygame.core.model.town.TownReadResult
import com.emm.mygame.core.model.town.TownResourceKind
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.model.town.building.TownBuildingKind
import com.emm.mygame.core.projection.town.ReadyTime
import com.emm.mygame.core.projection.town.building.BlockReason
import com.emm.mygame.core.projection.town.building.Shortfall
import com.emm.mygame.core.testing.FakeTownRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class TownReadyMinuteViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val towns: FakeTownRepository = FakeTownRepository()

    private val risingMoney: List<TownSnapshot.Stock> =
        stocksOf(stockOf(TownResourceKind.Money, amount = 40, ratePerHour = 60.0))

    private val costlyFarm: TownSnapshot.Building = TownSnapshot.Building(
        TownBuildingKind.Farm,
        level = 1,
        next = nextLevelOf(costs = listOf(TownSnapshot.Cost(TownResourceKind.Money, 60)), people = 3),
    )

    private val shortFarmReason: BlockReason.Resources = BlockReason.Resources(
        shortfalls = listOf(Shortfall(TownResourceKind.Money, 20)),
        ready = ReadyTime(remaining = 20.minutes, readyAt = readInstant + 20.minutes),
    )

    @Test
    fun `names the ready minute when only resources are short`() = runTest {
        val viewModel: TownViewModel = homeViewModel(townOf(stocks = risingMoney, places = placesOf(costlyFarm)))

        assertEquals(shortFarmReason, placeOf(viewModel, TownBuildingKind.Farm).block)
    }

    @Test
    fun `names no ready minute when people are short too`() = runTest {
        val viewModel: TownViewModel = homeViewModel(
            townOf(
                stocks = risingMoney,
                people = TownSnapshot.People(supplied = 2, free = 2, atWork = 0),
                places = placesOf(costlyFarm),
            ),
        )

        assertEquals(
            BlockReason.PeopleShort(needed = 3, free = 2),
            placeOf(viewModel, TownBuildingKind.Farm).block,
        )
    }

    @Test
    fun `counts the ready minute down on the repaint without a read`() = runTest {
        val viewModel: TownViewModel = homeViewModel(townOf(stocks = risingMoney, places = placesOf(costlyFarm)))

        advanceTimeBy(1.minutes)
        runCurrent()

        assertEquals(
            ReadyTime(remaining = 19.minutes, readyAt = readInstant + 20.minutes),
            (placeOf(viewModel, TownBuildingKind.Farm).block as BlockReason.Resources).ready,
        )
        assertEquals(1, towns.readCount)
    }

    @Test
    fun `counts a place's last minute before its ready minute down every second`() = runTest {
        val viewModel: TownViewModel = homeViewModel(townOf(stocks = risingMoney, places = placesOf(costlyFarm)))

        advanceTimeBy(19.minutes + 1.seconds)
        runCurrent()
        val first: ReadyTime? = placeReadyOf(viewModel)
        advanceTimeBy(1.seconds)
        runCurrent()

        assertEquals(59.seconds, first?.remaining)
        assertEquals(58.seconds, placeReadyOf(viewModel)?.remaining)
    }

    @Test
    fun `dates the ready minute on the device clock`() = runTest {
        val viewModel: TownViewModel = homeViewModel(
            townOf(stocks = risingMoney, places = placesOf(costlyFarm)),
            start = readInstant - 5.minutes,
        )

        assertEquals(
            ReadyTime(remaining = 20.minutes, readyAt = readInstant + 15.minutes),
            (placeOf(viewModel, TownBuildingKind.Farm).block as BlockReason.Resources).ready,
        )
    }

    private fun placeReadyOf(viewModel: TownViewModel): ReadyTime? =
        (placeOf(viewModel, TownBuildingKind.Farm).block as? BlockReason.Resources)?.ready

    private fun TestScope.homeViewModel(town: TownSnapshot, start: Instant = readInstant): TownViewModel {
        towns.answerRead(TownReadResult.Read(town))
        return townViewModelOf(towns, start)
    }
}
