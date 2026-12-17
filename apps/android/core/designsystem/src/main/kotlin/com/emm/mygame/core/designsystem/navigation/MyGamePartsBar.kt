package com.emm.mygame.core.designsystem.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.art.MyGameIcon
import com.emm.mygame.core.designsystem.art.MyGameIcons
import com.emm.mygame.core.designsystem.control.MyGameTextTarget
import com.emm.mygame.core.designsystem.control.MyGameTrack
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.PreviewMyGame

@Composable
fun MyGamePartsBar(
    partCount: Int,
    openPart: Int,
    filled: Float,
    closeLabel: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MyGameSpacing.step2),
        modifier = modifier.fillMaxWidth(),
    ) {
        MyGameTextTarget(
            isEnabled = true,
            onClick = onClose,
            modifier = Modifier.semantics { contentDescription = closeLabel },
        ) {
            MyGameIcon(icon = MyGameIcons.cross, tint = MyGameTheme.colors.ink)
        }
        PartTracks(partCount = partCount, openPart = openPart, filled = filled, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun PartTracks(partCount: Int, openPart: Int, filled: Float, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(MyGameSpacing.step2),
        modifier = modifier.semantics {
            progressBarRangeInfo = ProgressBarRangeInfo((openPart + filled) / partCount, 0f..1f)
        },
    ) {
        repeat(partCount) { part: Int ->
            MyGameTrack(
                filled = filledOf(part = part, openPart = openPart, filled = filled),
                color = MyGameTheme.colors.ink,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private fun filledOf(part: Int, openPart: Int, filled: Float): Float = when {
    part < openPart -> 1f
    part == openPart -> filled
    else -> 0f
}

@PreviewMyGame
@Composable
private fun MyGamePartsBarPreview() {
    MyGamePreviewSurface {
        MyGamePartsBar(partCount = 3, openPart = 0, filled = 0.4f, closeLabel = "Close", onClose = {})
        MyGamePartsBar(partCount = 3, openPart = 1, filled = 0f, closeLabel = "Close", onClose = {})
        MyGamePartsBar(partCount = 3, openPart = 2, filled = 1f, closeLabel = "Close", onClose = {})
    }
}
