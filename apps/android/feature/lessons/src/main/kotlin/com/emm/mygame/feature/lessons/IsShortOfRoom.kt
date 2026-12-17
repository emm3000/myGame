package com.emm.mygame.feature.lessons

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val roomForAFixedTop: Dp = 600.dp

@Composable
@ReadOnlyComposable
internal fun isShortOfRoom(): Boolean {
    val density: Density = LocalDensity.current
    val height: Dp = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }
    return height / density.fontScale < roomForAFixedTop
}
