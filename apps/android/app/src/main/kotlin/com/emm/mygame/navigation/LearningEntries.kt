package com.emm.mygame.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.mygame.Destination
import com.emm.mygame.feature.learning.reviews.ReviewRoute
import com.emm.mygame.feature.shell.FrameKind

internal fun EntryProviderScope<NavKey>.reviewEntry(
    navigator: Navigator,
    onTaskAnswer: () -> Unit,
) {
    entry<Destination.Review> {
        SignedInFrame(kind = FrameKind.Task, navigator = navigator) {
            ReviewRoute(
                onAnswer = onTaskAnswer,
                onDone = navigator::back,
            )
        }
    }
}
