package com.emm.mygame.core.network.town.school

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.town.TownResourceKind
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.network.generated.models.TownOverviewSkillsInner

internal fun TownOverviewSkillsInner.toEarnedSkill(): TownSnapshot.EarnedSkill? {
    val kind: TownResourceKind = resource.toTownResourceKind() ?: return null
    return TownSnapshot.EarnedSkill(LessonId(lessonId), kind, ratePercent)
}

private fun TownOverviewSkillsInner.Resource.toTownResourceKind(): TownResourceKind? = when (this) {
    TownOverviewSkillsInner.Resource.money -> TownResourceKind.Money
    TownOverviewSkillsInner.Resource.food -> TownResourceKind.Food
    TownOverviewSkillsInner.Resource.power -> TownResourceKind.Power
    TownOverviewSkillsInner.Resource.material -> TownResourceKind.Material
    TownOverviewSkillsInner.Resource.unknown_default_open_api -> null
}
