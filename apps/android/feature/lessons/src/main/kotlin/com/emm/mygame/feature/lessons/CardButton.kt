package com.emm.mygame.feature.lessons

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.control.MyGameButton
import com.emm.mygame.core.designsystem.control.MyGameGoOutlinedButton
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.ui.rememberPlayerCopy

@Composable
internal fun CardButton(
    label: MyGameLabel,
    isNow: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isBusy: Boolean = false,
) {
    val busyDescription: MyGameLabel = rememberPlayerCopy().chrome(R.string.lessons_waiting)
    if (isNow) {
        MyGameButton(
            label = label,
            isBusy = isBusy,
            busyDescription = busyDescription,
            onClick = onClick,
            modifier = modifier,
        )
    } else {
        MyGameGoOutlinedButton(
            label = label,
            isBusy = isBusy,
            busyDescription = busyDescription,
            onClick = onClick,
            modifier = modifier,
        )
    }
}
