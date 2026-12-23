package com.emm.mygame.feature.learning.reviews.sitting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.frame.MyGameBlock
import com.emm.mygame.core.designsystem.frame.MyGameCard
import com.emm.mygame.core.designsystem.frame.blockHueOf
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.feature.learning.R
import com.emm.mygame.feature.learning.reviews.ReviewUiState

@Composable
internal fun LessonReady(ready: ReviewUiState.LessonReady, modifier: Modifier = Modifier) {
    val number: Int = ready.number ?: return
    MyGameBlock(hue = blockHueOf(number - 1), modifier = modifier) {
        MyGameText(
            label = chromeResource(R.string.review_lesson_ready, "number" to number.toString()),
            style = MyGameTypography.display,
            color = MyGameTheme.colors.onBlock,
            modifier = Modifier.semantics { heading() },
        )
    }
}

@Composable
internal fun ReviewEnd(
    line: MyGameLabel,
    modifier: Modifier = Modifier,
    otherLine: MyGameLabel? = null,
    sitting: ReviewUiState.SittingEnd? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step6), modifier = modifier) {
        MyGameCard {
            Column(
                verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step2),
                modifier = Modifier.padding(vertical = MyGameSpacing.step4),
            ) {
                sitting?.let { ended: ReviewUiState.SittingEnd -> FirstTryCount(sitting = ended) }
                Box {
                    otherLine?.let { other: MyGameLabel -> HeldHeight(line = other) }
                    EndLine(line = line, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                }
            }
        }
        if (sitting != null && sitting.missed.isNotEmpty()) MissedWords(sitting = sitting)
        if (sitting != null && sitting.learned.isNotEmpty()) LearnedWords(sitting = sitting)
    }
}

@Composable
private fun HeldHeight(line: MyGameLabel) {
    EndLine(line = line, modifier = Modifier.alpha(0f).clearAndSetSemantics { })
}

@Composable
private fun EndLine(line: MyGameLabel, modifier: Modifier = Modifier) {
    MyGameText(label = line, style = MyGameTypography.body, color = MyGameTheme.colors.ink, modifier = modifier)
}

@Composable
private fun FirstTryCount(sitting: ReviewUiState.SittingEnd, modifier: Modifier = Modifier) {
    MyGameText(
        text = fixedCopyResource(
            R.string.review_end_count,
            "had" to sitting.firstTryCount.toString(),
            "total" to sitting.answeredCount,
        ),
        style = MyGameTypography.title,
        color = MyGameTheme.colors.ink,
        modifier = modifier.semantics { heading() },
    )
}
