package com.emm.mygame.core.network.town

import com.emm.mygame.core.model.town.SeasonDurationPercent
import com.emm.mygame.core.model.town.SeasonInForce
import com.emm.mygame.core.model.town.SeasonKind
import com.emm.mygame.core.model.town.SeasonProductionPercent
import com.emm.mygame.core.model.town.TownLabel
import com.emm.mygame.core.model.town.TownResourceKind
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.network.generated.models.ResourceAmounts
import com.emm.mygame.core.network.generated.models.TownJob
import com.emm.mygame.core.network.generated.models.TownOverview
import com.emm.mygame.core.network.generated.models.TownOverviewAway
import com.emm.mygame.core.network.generated.models.TownOverviewSeason
import com.emm.mygame.core.network.generated.models.TownOverviewSkillsInner
import com.emm.mygame.core.network.generated.models.TownOverviewStocksMoney
import com.emm.mygame.core.network.platform.toKotlinInstant
import com.emm.mygame.core.network.town.building.toBuildings
import com.emm.mygame.core.network.town.building.toWork
import com.emm.mygame.core.network.town.guidance.toTipKind
import com.emm.mygame.core.network.town.hiring.toHiring
import com.emm.mygame.core.network.town.jobs.toJob
import com.emm.mygame.core.network.town.school.toEarnedSkill

internal fun TownOverview.toSnapshot(): TownSnapshot? {
    val townLabel: TownLabel = label.toTownLabel() ?: return null
    val places: List<TownSnapshot.Building> = toBuildings() ?: return null
    val townWork: TownSnapshot.Work = work.toWork() ?: return null
    val earnedSkills: List<TownSnapshot.EarnedSkill> = skills.map { skill: TownOverviewSkillsInner ->
        skill.toEarnedSkill() ?: return null
    }
    val townHiring: TownSnapshot.Hiring = hiring.toHiring() ?: return null
    val townJob: TownSnapshot.Job? = job?.let { out: TownJob -> out.toJob() ?: return null }
    return TownSnapshot(
        name = name,
        label = townLabel,
        seasonInForce = season?.toSeasonInForce(),
        seasonEndsAt = season?.endsAt?.toKotlinInstant(),
        stocks = listOf(
            stocks.money.toStock(TownResourceKind.Money),
            stocks.food.toStock(TownResourceKind.Food),
            stocks.power.toStock(TownResourceKind.Power),
            stocks.material.toStock(TownResourceKind.Material),
        ),
        people = TownSnapshot.People(supplied = people.supplied, free = people.free, atWork = people.atWork),
        buildings = places,
        work = townWork,
        skills = earnedSkills,
        stableWordCount = stableWordCount,
        retainedWordCount = retainedWordCount,
        hiring = townHiring,
        job = townJob,
        tip = tip?.toTipKind(),
        away = away?.toAway(),
        readAt = readAt.toKotlinInstant(),
    )
}

private fun TownOverviewSeason.toSeasonInForce(): SeasonInForce? {
    val seasonKind: SeasonKind = kind.toSeasonKind() ?: return null
    return SeasonInForce(
        kind = seasonKind,
        year = year,
        productionPercent = SeasonProductionPercent(
            money = productionPercent.money,
            food = productionPercent.food,
            power = productionPercent.power,
            material = productionPercent.material,
        ),
        durationPercent = SeasonDurationPercent(
            build = durationPercent.build,
            study = durationPercent.study,
            hire = durationPercent.hire,
            road = durationPercent.road,
        ),
    )
}

private fun TownOverviewSeason.Kind.toSeasonKind(): SeasonKind? = when (this) {
    TownOverviewSeason.Kind.spring -> SeasonKind.Spring
    TownOverviewSeason.Kind.summer -> SeasonKind.Summer
    TownOverviewSeason.Kind.fall -> SeasonKind.Fall
    TownOverviewSeason.Kind.winter -> SeasonKind.Winter
    TownOverviewSeason.Kind.unknown_default_open_api -> null
}

private fun TownOverview.Label.toTownLabel(): TownLabel? = when (this) {
    TownOverview.Label.town -> TownLabel.Town
    TownOverview.Label.city -> TownLabel.City
    TownOverview.Label.unknown_default_open_api -> null
}

private fun TownOverviewStocksMoney.toStock(kind: TownResourceKind): TownSnapshot.Stock = TownSnapshot.Stock(
    kind = kind,
    amount = amount.toLong(),
    ratePerHour = ratePerHour,
    capacity = capacity.toLong(),
    fullAt = fullAt?.toKotlinInstant(),
)

internal fun ResourceAmounts.toCosts(): List<TownSnapshot.Cost> = listOf(
    TownSnapshot.Cost(TownResourceKind.Money, money.toLong()),
    TownSnapshot.Cost(TownResourceKind.Food, food.toLong()),
    TownSnapshot.Cost(TownResourceKind.Power, power.toLong()),
    TownSnapshot.Cost(TownResourceKind.Material, material.toLong()),
).filter { cost: TownSnapshot.Cost -> cost.amount > 0 }

private fun TownOverviewAway.toAway(): TownSnapshot.Away = TownSnapshot.Away(gained.toCosts())
