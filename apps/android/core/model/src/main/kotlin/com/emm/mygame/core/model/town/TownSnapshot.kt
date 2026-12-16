package com.emm.mygame.core.model.town

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.town.building.NeededWordKind
import com.emm.mygame.core.model.town.building.TownBuildingKind
import com.emm.mygame.core.model.town.guidance.TipKind
import com.emm.mygame.core.model.town.hiring.TownHireKind
import kotlin.time.Duration
import kotlin.time.Instant

data class TownSnapshot(
    val name: String,
    val label: TownLabel,
    val seasonInForce: SeasonInForce?,
    val seasonEndsAt: Instant?,
    val stocks: List<Stock>,
    val people: People,
    val buildings: List<Building>,
    val work: Work,
    val skills: List<EarnedSkill>,
    val stableWordCount: Int,
    val retainedWordCount: Int,
    val hiring: Hiring,
    val tip: TipKind?,
    val readAt: Instant,
) {

    data class Stock(
        val kind: TownResourceKind,
        val amount: Long,
        val ratePerHour: Double,
        val capacity: Long,
        val fullAt: Instant?,
    )

    data class People(val supplied: Int, val free: Int, val atWork: Int)

    data class Building(val kind: TownBuildingKind, val level: Int, val next: NextLevel?)

    data class NextLevel(
        val level: Int,
        val costs: List<Cost>,
        val duration: Duration,
        val people: Int,
        val wordsNeeded: WordsNeeded?,
    )

    data class WordsNeeded(val count: Int, val standing: NeededWordKind, val held: Int)

    data class Cost(val kind: TownResourceKind, val amount: Long)

    data class Work(val slot: WorkItem?, val waitingList: List<WorkItem>, val cap: Int)

    data class WorkItem(
        val building: TownBuildingKind,
        val level: Int,
        val startsAt: Instant,
        val finishesAt: Instant,
    )

    data class EarnedSkill(val lesson: LessonId, val resource: TownResourceKind, val ratePercent: Int)

    data class Hiring(
        val order: HiringOrder?,
        val hires: Map<TownHireKind, Int>,
        val terms: Map<TownHireKind, HireTerms>,
    )

    data class HiringOrder(
        val hire: TownHireKind,
        val count: Int,
        val delivered: Int,
        val secondsPerHire: Int,
        val startedAt: Instant,
        val endsAt: Instant,
    )

    data class HireTerms(val costs: List<Cost>, val secondsPerHire: Int, val people: Int, val requiredOfficeLevel: Int)
}
