package com.emm.mygame.core.designsystem.frame

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameStrokeWidths

val MARKED_WORD: SemanticsPropertyKey<String> = SemanticsPropertyKey("MARKED_WORD")

private var SemanticsPropertyReceiver.markedWord: String by MARKED_WORD

internal fun TextStyle.marked(): TextStyle = copy(fontWeight = FontWeight.SemiBold)

internal fun SemanticsPropertyReceiver.markedAs(text: String, style: TextStyle) {
    markedWord = text
    frameStyle = style
}

@Composable
internal fun FrameMarkedText(text: String, ink: TextStyle, isUnderlined: Boolean) {
    val marked: TextStyle = ink.marked()
    var layout: TextLayoutResult? by remember { mutableStateOf(null) }
    MyGameText(
        text = text,
        style = marked,
        color = marked.color,
        modifier = Modifier
            .clearAndSetSemantics { markedAs(text, marked) }
            .drawBehind {
                if (!isUnderlined) return@drawBehind
                layout?.let { drawn: TextLayoutResult -> drawDottedUnderline(drawn, marked.color) }
            },
        onTextLayout = { drawn: TextLayoutResult -> layout = drawn },
    )
}

private fun DrawScope.drawDottedUnderline(layout: TextLayoutResult, color: Color) {
    for (line: Int in 0 until layout.lineCount) {
        drawDots(
            from = layout.getLineLeft(line),
            to = layout.getLineRight(line),
            y = layout.getLineBottom(line) + MyGameStrokeWidths.hairline.toPx() + MyGameStrokeWidths.mark.toPx() / 2,
            color = color,
        )
    }
}

private fun DrawScope.drawDots(from: Float, to: Float, y: Float, color: Color) {
    val radius: Float = MyGameStrokeWidths.mark.toPx() / 2
    val first: Float = from + radius
    val last: Float = to - radius
    val period: Float = MyGameStrokeWidths.mark.toPx() + MyGameSpacing.step1.toPx()
    val gaps: Int = ((last - first) / period).toInt().coerceAtLeast(1)
    val step: Float = (last - first) / gaps
    for (dot: Int in 0..gaps) {
        drawCircle(color = color, radius = radius, center = Offset(first + dot * step, y))
    }
}
