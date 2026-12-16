package com.emm.mygame.feature.learning.reviews.sentence

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.AnnotatedString
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.feature.learning.R

@Composable
internal fun ColumnScope.WholeFrame(frame: AnnotatedString) {
    MyGameText(
        text = fixedCopyResource(R.string.review_comparison_frame),
        style = MyGameTypography.label,
        color = MyGameTheme.colors.onBlock,
    )
    MyGameText(
        text = frame,
        style = MyGameTypography.reading,
        color = MyGameTheme.colors.onBlock,
    )
}
