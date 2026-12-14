package com.emm.mygame.navigation

internal sealed interface TownFollowIntent {

    data class ScreenShown(val isLearnerReadOnOpen: Boolean) : TownFollowIntent

    data object TaskAnswered : TownFollowIntent
}
