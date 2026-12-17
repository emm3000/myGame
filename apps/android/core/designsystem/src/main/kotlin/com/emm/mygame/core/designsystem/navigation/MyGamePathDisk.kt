package com.emm.mygame.core.designsystem.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import com.emm.mygame.core.designsystem.art.MyGameIcon
import com.emm.mygame.core.designsystem.art.MyGameIcons
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameColors
import com.emm.mygame.core.designsystem.theme.MyGameSizes
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameStrokeWidths
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography

internal const val PATH_CHECK: String = "path_check"

internal const val PATH_RING: String = "path_ring"

internal val pathDiskSide: Dp = MyGameSizes.control + MyGameSpacing.step2 * 2

@Composable
internal fun MyGamePathDisk(mark: MyGamePathMark, step: MyGamePathStep, modifier: Modifier = Modifier) {
    val colors: MyGameColors = MyGameTheme.colors
    val ink: Color = if (step == MyGamePathStep.Ahead) colors.ink else colors.onBlock
    Box(contentAlignment = Alignment.Center, modifier = modifier.size(pathDiskSide).speaks(mark)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(MyGameSizes.control)
                .background(color = groundOf(step, colors), shape = CircleShape)
                .border(MyGameStrokeWidths.hairline, colors.lineStrong, CircleShape),
        ) {
            if (step == MyGamePathStep.Done) {
                MyGameIcon(icon = MyGameIcons.check, tint = ink, modifier = Modifier.testTag(PATH_CHECK))
            } else {
                PathFace(mark = mark, ink = ink)
            }
        }
        if (step == MyGamePathStep.Now) PathRing(color = colors.ink)
    }
}

@Composable
private fun PathFace(mark: MyGamePathMark, ink: Color) {
    when (mark) {
        is MyGamePathMark.Number -> MyGameText(
            text = mark.number.toString(),
            style = MyGameTypography.title,
            color = ink,
            modifier = Modifier.clearAndSetSemantics {},
        )
        is MyGamePathMark.Symbol -> MyGameIcon(icon = mark.icon, tint = ink)
    }
}

@Composable
private fun PathRing(color: Color) {
    Box(
        modifier = Modifier
            .testTag(PATH_RING)
            .fillMaxSize()
            .padding(MyGameStrokeWidths.hairline)
            .border(MyGameStrokeWidths.focus, color, CircleShape),
    )
}

private fun Modifier.speaks(mark: MyGamePathMark): Modifier = when (mark) {
    is MyGamePathMark.Number -> semantics { text = AnnotatedString(mark.spoken) }
    is MyGamePathMark.Symbol -> this
}

private fun groundOf(step: MyGamePathStep, colors: MyGameColors): Color = when (step) {
    MyGamePathStep.Done -> colors.blockMint
    MyGamePathStep.Now -> colors.blockPeach
    MyGamePathStep.Ahead -> colors.surfaceRaised
}
