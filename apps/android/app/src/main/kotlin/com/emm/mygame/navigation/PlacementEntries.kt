package com.emm.mygame.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.mygame.Destination
import com.emm.mygame.feature.placement.PlacementRoute
import com.emm.mygame.feature.shell.FrameKind

internal fun EntryProviderScope<NavKey>.placementEntry(
    navigator: Navigator,
    onTaskAnswer: () -> Unit,
) {
    entry<Destination.Placement> {
        SignedInFrame(kind = FrameKind.Task, navigator = navigator) {
            PlacementRoute(
                onEnd = onTaskAnswer,
                onDone = navigator::back,
            )
        }
    }
}
