package com.emm.mygame.feature.learning.tab

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import com.emm.mygame.core.designsystem.theme.MyGameSizes

@Composable
internal fun Modifier.revealWhenOutOfView(key: Any): Modifier {
    val requester: BringIntoViewRequester = remember { BringIntoViewRequester() }
    val placed: MutableState<LayoutCoordinates?> = remember { mutableStateOf(null) }
    val leastInView: Float = with(LocalDensity.current) { MyGameSizes.control.toPx() }
    LaunchedEffect(key) {
        withFrameNanos { }
        val heightInView: Float = placed.value?.takeIf(LayoutCoordinates::isAttached)?.boundsInRoot()?.height ?: 0f
        if (heightInView < leastInView) requester.bringIntoView()
    }
    return onGloballyPositioned { drawn: LayoutCoordinates -> placed.value = drawn }.bringIntoViewRequester(requester)
}
