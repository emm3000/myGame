package com.emm.mygame.navigation

import androidx.navigation3.runtime.NavKey
import com.emm.mygame.Destination
import com.emm.mygame.feature.shell.bar.Tab

internal val Tab.root: Destination
    get() = when (this) {
        Tab.Home -> Destination.Home
        Tab.Review -> Destination.ReviewTab
        Tab.Me -> Destination.Me
    }

internal fun List<NavKey>.openTab(): Tab? {
    if (firstOrNull() != Destination.Home || isOnTask()) return null
    return tabUnder()
}

internal fun List<NavKey>.isOnTask(): Boolean = lastOrNull().isTask()

internal fun List<NavKey>.tabUnder(): Tab =
    Tab.entries.firstOrNull { tab: Tab -> tab != Tab.Home && getOrNull(1) == tab.root } ?: Tab.Home

internal fun List<NavKey>.isOnTabRoot(): Boolean = openTab()?.let { tab: Tab -> lastOrNull() == tab.root } == true

private fun NavKey?.isTask(): Boolean = when (this) {
    Destination.Review,
    Destination.Placement,
    is Destination.LessonWords,
    is Destination.LessonReviews,
    is Destination.StudyAgain,
    Destination.Practice,
    is Destination.PracticeMissed,
    Destination.Talk,
    Destination.Call,
    -> true
    else -> false
}
