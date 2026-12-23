package com.emm.mygame.feature.learning.reviews.sitting

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize

@Composable
internal fun NeverShorter(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val tallestDrawn: MutableIntState = remember { mutableIntStateOf(0) }
    val heldHeight: Dp = with(LocalDensity.current) { tallestDrawn.intValue.toDp() }
    Box(
        propagateMinConstraints = true,
        modifier = modifier
            .onSizeChanged { drawn: IntSize -> tallestDrawn.intValue = drawn.height }
            .heightIn(min = heldHeight),
    ) {
        content()
    }
}
