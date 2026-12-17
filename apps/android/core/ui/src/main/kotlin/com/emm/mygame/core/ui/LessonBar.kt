package com.emm.mygame.core.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.navigation.MyGamePartsBar
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.PreviewMyGame

@Composable
fun LessonBar(
    part: LessonPart,
    filled: Float,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    firstPart: LessonPart = LessonPart.Words,
    lastPart: LessonPart = LessonPart.Reviews,
) {
    MyGamePartsBar(
        partCount = lastPart.ordinal - firstPart.ordinal + 1,
        openPart = part.ordinal - firstPart.ordinal,
        filled = filled,
        closeLabel = fixedCopyResource(R.string.ui_lesson_close),
        onClose = onClose,
        modifier = modifier.padding(horizontal = MyGameSpacing.step4),
    )
}

@PreviewMyGame
@Composable
private fun LessonBarPreview() {
    MyGamePreviewSurface {
        LessonBar(part = LessonPart.OutLoud, filled = 0.4f, onClose = {})
        LessonBar(part = LessonPart.OutLoud, filled = 0.4f, onClose = {}, lastPart = LessonPart.OutLoud)
        LessonBar(
            part = LessonPart.OutLoud,
            filled = 0.4f,
            onClose = {},
            firstPart = LessonPart.OutLoud,
            lastPart = LessonPart.OutLoud,
        )
    }
}
