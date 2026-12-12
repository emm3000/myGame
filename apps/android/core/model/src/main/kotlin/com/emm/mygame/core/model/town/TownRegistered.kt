package com.emm.mygame.core.model.town

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.town.building.TownBuildingKind

data class TownRegistered(
    val raisedPlaces: List<RaisedPlace>,
    val finishedLesson: LessonId?,
) {

    data class RaisedPlace(val kind: TownBuildingKind, val levelBefore: Int)

    companion object {
        val nothing: TownRegistered = TownRegistered(raisedPlaces = emptyList(), finishedLesson = null)
    }
}

fun registeredBetween(previous: TownSnapshot, next: TownSnapshot): TownRegistered = TownRegistered(
    raisedPlaces = next.buildings.mapNotNull { place: TownSnapshot.Building -> previous.raisedPlaceOf(place) },
    finishedLesson = previous.lessonFinishedIn(next),
)

private fun TownSnapshot.raisedPlaceOf(place: TownSnapshot.Building): TownRegistered.RaisedPlace? {
    val levelBefore: Int = buildings.firstOrNull { held: TownSnapshot.Building -> held.kind == place.kind }?.level
        ?: return null
    return if (place.level > levelBefore) TownRegistered.RaisedPlace(place.kind, levelBefore) else null
}

private fun TownSnapshot.lessonFinishedIn(next: TownSnapshot): LessonId? {
    val running: LessonId = lessonSlot?.lesson ?: return null
    val isShelvedStudied: Boolean = next.lessons.any { lesson: TownSnapshot.Lesson ->
        lesson.id == running && lesson.isStudied
    }
    val isReleasedStudied: Boolean = next.releasedLessons.any { lesson: TownSnapshot.ReleasedLesson ->
        lesson.id == running && lesson.isStudied
    }
    return running.takeIf { isShelvedStudied || isReleasedStudied }
}
