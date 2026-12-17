package com.emm.mygame.core.designsystem.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.MultiContentMeasurePolicy
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.designsystem.theme.PreviewMyGame

@Composable
fun MyGameTabHeader(
    title: String,
    modifier: Modifier = Modifier,
    end: @Composable () -> Unit = {},
) {
    MyGameTabHeader(
        title = MyGameLabel(text = title, translation = null),
        modifier = modifier,
        end = end,
    )
}

@Composable
fun MyGameTabHeader(
    title: MyGameLabel,
    modifier: Modifier = Modifier,
    end: @Composable () -> Unit = {},
) {
    Layout(
        contents = listOf({ TabTitle(title = title) }, end),
        measurePolicy = tabHeaderMeasurePolicy,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun TabTitle(title: MyGameLabel) {
    Box(modifier = Modifier.semantics(mergeDescendants = true) { heading() }) {
        MyGameText(label = title, style = MyGameTypography.headline, color = MyGameTheme.colors.ink)
    }
}

private class TabHeaderParts(val titles: List<Measurable>, val ends: List<Measurable>)

private val tabHeaderMeasurePolicy: MultiContentMeasurePolicy =
    MultiContentMeasurePolicy { measurables: List<List<Measurable>>, constraints: Constraints ->
        val parts = TabHeaderParts(titles = measurables[0], ends = measurables[1])
        val width: Int = constraints.maxWidth
        val gap: Int = MyGameSpacing.step4.roundToPx()
        val startMaxWidth: Int = if (parts.ends.isEmpty()) width else width - gap - parts.ends.minIntrinsicWidthOf()
        val isOneRow: Boolean = parts.ends.isEmpty() || parts.fitsStartIn(startMaxWidth)
        if (isOneRow) oneRow(parts, width, startMaxWidth, gap) else stacked(parts, width)
    }

private fun TabHeaderParts.fitsStartIn(startMaxWidth: Int): Boolean {
    val oneLineHeight: Int = titles.minIntrinsicHeightAt(Constraints.Infinity)
    val wrappedHeight: Int = titles.minIntrinsicHeightAt(startMaxWidth)
    return titles.minIntrinsicWidthOf() <= startMaxWidth && wrappedHeight <= TITLE_LINES_BESIDE_END * oneLineHeight
}

private fun MeasureScope.oneRow(parts: TabHeaderParts, width: Int, startMaxWidth: Int, gap: Int): MeasureResult {
    val startConstraints = Constraints(maxWidth = maxOf(0, startMaxWidth))
    val titles: List<Placeable> = parts.titles.measureEach(startConstraints)
    val startShare: Int = titles.maxWidth() + gap
    val ends: List<Placeable> = parts.ends.measureEach(Constraints(maxWidth = maxOf(0, width - startShare)))
    val titleHeight: Int = titles.maxHeight()
    val endHeight: Int = ends.maxHeight()
    val rowHeight: Int = maxOf(titleHeight, endHeight)
    val titleTop: Int = (rowHeight - titleHeight) / 2
    val endTop: Int = (rowHeight - endHeight) / 2
    return layout(width, rowHeight) {
        titles.forEach { placeable: Placeable -> placeable.place(0, titleTop) }
        ends.forEach { placeable: Placeable -> placeable.place(width - placeable.width, endTop) }
    }
}

private fun MeasureScope.stacked(parts: TabHeaderParts, width: Int): MeasureResult {
    val rowConstraints = Constraints(maxWidth = width)
    val titles: List<Placeable> = parts.titles.measureEach(rowConstraints)
    val ends: List<Placeable> = parts.ends.measureEach(rowConstraints)
    val endTop: Int = titles.maxHeight() + MyGameSpacing.step2.roundToPx()
    return layout(width, endTop + ends.maxHeight()) {
        titles.forEach { placeable: Placeable -> placeable.place(0, 0) }
        ends.forEach { placeable: Placeable -> placeable.place(0, endTop) }
    }
}

private fun List<Measurable>.measureEach(constraints: Constraints): List<Placeable> =
    map { measurable: Measurable -> measurable.measure(constraints) }

private fun List<Measurable>.minIntrinsicWidthOf(): Int =
    maxOfOrNull { measurable: Measurable -> measurable.minIntrinsicWidth(Constraints.Infinity) } ?: 0

private fun List<Measurable>.minIntrinsicHeightAt(width: Int): Int =
    maxOfOrNull { measurable: Measurable -> measurable.minIntrinsicHeight(width) } ?: 0

private fun List<Placeable>.maxHeight(): Int = maxOfOrNull(Placeable::height) ?: 0

private fun List<Placeable>.maxWidth(): Int = maxOfOrNull(Placeable::width) ?: 0

private const val TITLE_LINES_BESIDE_END: Int = 2

@PreviewMyGame
@Composable
private fun MyGameTabHeaderPreview() {
    MyGamePreviewSurface {
        MyGameTabHeader(
            title = "Riverton · Town",
            end = {
                MyGameRing(
                    count = 0,
                    total = 5,
                    countBefore = 0,
                    label = MyGameLabel(text = "0 of 5 words learned", translation = null),
                )
            },
        )
    }
}
