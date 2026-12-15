package com.emm.mygame.navigation

internal sealed interface ShellReadsIntent {

    data class ScreenShown(val follow: LearnerFollow) : ShellReadsIntent

    data object ScreenHidden : ShellReadsIntent

    data object TaskAnswered : ShellReadsIntent
}
