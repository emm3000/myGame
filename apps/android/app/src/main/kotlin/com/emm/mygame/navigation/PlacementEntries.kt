package com.emm.mygame.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.mygame.Destination
import com.emm.mygame.feature.placement.PlacementRoute
import com.emm.mygame.feature.shell.FrameKind

internal fun EntryProviderScope<NavKey>.placementEntry(navigator: Navigator) {
    entry<Destination.Placement> {
        SignedInFrame(kind = FrameKind.Task, navigator = navigator) {
            PlacementRoute(onDone = { navigator.close(Destination.Placement) })
        }
    }
}
