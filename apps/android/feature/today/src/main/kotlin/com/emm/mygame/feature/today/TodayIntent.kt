package com.emm.mygame.feature.today

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.town.building.TownBuildingKind
import com.emm.mygame.core.ui.ReadingSpan

sealed interface TodayIntent {

    data object ScreenShown : TodayIntent

    data object ScreenHidden : TodayIntent

    data object ScreenLeft : TodayIntent

    data object RetryTapped : TodayIntent

    data class StudyTapped(val lesson: LessonId) : TodayIntent

    data object NewsCloseTapped : TodayIntent

    data class BuildTapped(val building: TownBuildingKind) : TodayIntent

    data class FrameWordTapped(val at: ReadingSpan) : TodayIntent

    data class SayTapped(val sentence: String) : TodayIntent

    data class RecordAnswered(val isGranted: Boolean) : TodayIntent

    sealed interface Voice : TodayIntent

    data object ListenTapped : Voice

    data object RecordTapped : Voice

    data object StopTapped : Voice

    data object PlayTakeTapped : Voice

    data object RecordSettingsTapped : Voice
}
