package com.emm.mygame.core.designsystem.navigation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameStrokeWidths
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.PreviewMyGame
import com.emm.mygame.core.designsystem.theme.isLargeType

private const val DOT_LENGTH: Float = 0.1f

@Composable
fun MyGamePathLine(from: MyGamePathTurn, to: MyGamePathTurn, modifier: Modifier = Modifier) {
    val dots: Color = MyGameTheme.colors.lineStrong
    val room: Float = if (isLargeType()) 0f else 1f - PATH_NODE_SHARE
    Canvas(modifier = modifier.fillMaxWidth().height(MyGameSpacing.step6)) {
        val diskCenter: Float = pathDiskSide.toPx() / 2
        drawLine(
            color = dots,
            start = Offset(x = size.width * room * from.shareOfRoom + diskCenter, y = 0f),
            end = Offset(x = size.width * room * to.shareOfRoom + diskCenter, y = size.height),
            strokeWidth = MyGameStrokeWidths.ring.toPx(),
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(DOT_LENGTH, MyGameSpacing.step2.toPx())),
        )
    }
}

@PreviewMyGame
@Composable
private fun MyGamePathLinePreview() {
    MyGamePreviewSurface {
        MyGamePathTurn.entries.forEach { turn: MyGamePathTurn ->
            MyGamePathLine(from = MyGamePathTurn.Start, to = turn)
        }
    }
}
