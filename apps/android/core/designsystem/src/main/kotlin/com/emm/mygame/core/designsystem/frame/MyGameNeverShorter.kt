package com.emm.mygame.core.designsystem.frame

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
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.designsystem.theme.PreviewMyGame

@Composable
fun MyGameNeverShorter(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val tallestDrawn: MutableIntState = remember { mutableIntStateOf(0) }
    val heldHeight: Dp = with(LocalDensity.current) { tallestDrawn.intValue.toDp() }
    Box(
        modifier = modifier
            .heightIn(min = heldHeight)
            .onSizeChanged { drawn: IntSize ->
                tallestDrawn.intValue = maxOf(tallestDrawn.intValue, drawn.height)
            },
    ) {
        content()
    }
}

@PreviewMyGame
@Composable
private fun MyGameNeverShorterPreview() {
    MyGamePreviewSurface {
        MyGameNeverShorter {
            MyGameText(
                text = "Next one: tomorrow.",
                style = MyGameTypography.body,
                color = MyGameTheme.colors.ink,
            )
        }
    }
}
