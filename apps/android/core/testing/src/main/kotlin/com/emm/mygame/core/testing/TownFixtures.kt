package com.emm.mygame.core.testing

import com.emm.mygame.core.model.town.TownLabel
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.model.town.building.TownBuildingKind
import kotlin.time.Instant

private val schoolOnly: List<TownSnapshot.Building> =
    listOf(TownSnapshot.Building(TownBuildingKind.School, level = 1, next = null))

private val schoolBesideAnUnbuiltOffice: List<TownSnapshot.Building> =
    schoolOnly + TownSnapshot.Building(TownBuildingKind.Office, level = 0, next = null)

fun townOf(readAt: Instant, hasOffice: Boolean = true): TownSnapshot = TownSnapshot(
    name = "Riverton",
    label = TownLabel.Town,
    seasonInForce = null,
    seasonEndsAt = null,
    stocks = emptyList(),
    people = TownSnapshot.People(supplied = 10, free = 4, atWork = 6),
    buildings = if (hasOffice) schoolBesideAnUnbuiltOffice else schoolOnly,
    work = TownSnapshot.Work(slot = null, waitingList = emptyList(), cap = 2),
    skills = emptyList(),
    stableWordCount = 0,
    retainedWordCount = 0,
    hiring = hiringOf(),
    job = null,
    tip = null,
    away = null,
    readAt = readAt,
)
