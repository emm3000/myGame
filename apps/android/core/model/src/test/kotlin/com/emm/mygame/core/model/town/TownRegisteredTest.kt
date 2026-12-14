package com.emm.mygame.core.model.town

import com.emm.mygame.core.model.town.building.TownBuildingKind
import com.emm.mygame.core.testing.hiringOf
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class TownRegisteredTest {

    private val firstReadAt: Instant = Instant.parse("2026-11-07T10:00:00Z")

    @Test
    fun `registers nothing when two reads agree`() {
        val town: TownSnapshot = townOf(homesLevel = 2)

        assertEquals(TownRegistered.nothing, registeredBetween(town, town.copy(readAt = firstReadAt + 1.minutes)))
    }

    @Test
    fun `registers each place whose level rose with the level it held`() {
        val before: TownSnapshot = townOf(homesLevel = 2, farmLevel = 0)
        val after: TownSnapshot = townOf(homesLevel = 3, farmLevel = 1)

        assertEquals(
            listOf(
                TownRegistered.RaisedPlace(TownBuildingKind.Homes, levelBefore = 2),
                TownRegistered.RaisedPlace(TownBuildingKind.Farm, levelBefore = 0),
            ),
            registeredBetween(before, after).raisedPlaces,
        )
    }

    @Test
    fun `registers no place whose level held`() {
        val before: TownSnapshot = townOf(homesLevel = 2, farmLevel = 1)
        val after: TownSnapshot = townOf(homesLevel = 2, farmLevel = 2)

        assertEquals(
            listOf(TownRegistered.RaisedPlace(TownBuildingKind.Farm, levelBefore = 1)),
            registeredBetween(before, after).raisedPlaces,
        )
    }

    private fun townOf(homesLevel: Int = 1, farmLevel: Int = 1): TownSnapshot = TownSnapshot(
        name = "Maple",
        label = TownLabel.Town,
        seasonInForce = null,
        seasonEndsAt = null,
        stocks = emptyList(),
        people = TownSnapshot.People(supplied = 4, free = 4, atWork = 0),
        buildings = listOf(
            TownSnapshot.Building(TownBuildingKind.Homes, level = homesLevel, next = null),
            TownSnapshot.Building(TownBuildingKind.Farm, level = farmLevel, next = null),
        ),
        work = TownSnapshot.Work(slot = null, waitingList = emptyList(), cap = 2),
        skills = emptyList(),
        stableWordCount = 0,
        retainedWordCount = 0,
        hiring = hiringOf(),
        job = null,
        tip = null,
        away = null,
        readAt = firstReadAt,
    )
}
