package com.emm.mygame.core.designsystem.control

import androidx.compose.ui.tooling.preview.PreviewParameterProvider

internal data class MyGamePillState(
    val label: String,
    val isBusy: Boolean,
    val busyDescription: String,
    val blockedReason: String?,
)

internal class MyGamePillStates : PreviewParameterProvider<MyGamePillState> {

    override val values: Sequence<MyGamePillState> = sequenceOf(
        MyGamePillState(label = "Start the reviews", isBusy = false, busyDescription = "Opening", blockedReason = null),
        MyGamePillState(
            label = "Start the reviews",
            isBusy = false,
            busyDescription = "Opening",
            blockedReason = "No reviews due now.",
        ),
        MyGamePillState(label = "Start the reviews", isBusy = true, busyDescription = "Opening", blockedReason = null),
        MyGamePillState(
            label = "Study the words of lesson 12 · 2:30",
            isBusy = false,
            busyDescription = "Studying",
            blockedReason = null,
        ),
    )
}
