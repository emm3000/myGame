package com.emm.mygame.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.mygame.Destination
import com.emm.mygame.feature.jobs.MapRoute
import com.emm.mygame.feature.shell.FrameKind
import com.emm.mygame.feature.shell.bar.Tab

internal fun EntryProviderScope<NavKey>.jobsEntry(navigator: Navigator) {
    entry<Destination.Map> {
        SignedInFrame(kind = FrameKind.Door, navigator = navigator) {
            MapRoute(
                onNoTown = { navigator.openTab(Tab.Town) },
            )
        }
    }
}
