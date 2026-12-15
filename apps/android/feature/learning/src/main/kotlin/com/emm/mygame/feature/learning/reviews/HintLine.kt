package com.emm.mygame.feature.learning.reviews

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.control.MyGameOutlinedButton
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.ReviewHint
import com.emm.mygame.core.model.learning.ReviewHintWord
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.core.ui.fixedLabel
import com.emm.mygame.core.ui.rememberRevealOnce
import com.emm.mygame.feature.learning.R

@Composable
internal fun HintLine(
    hint: ReviewHint?,
    isBusy: Boolean,
    onIntent: (ReviewIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (hint == null) {
        MyGameOutlinedButton(
            label = fixedLabel(R.string.review_hint),
            isBusy = isBusy,
            busyDescription = chromeResource(R.string.review_waiting),
            onClick = { onIntent(ReviewIntent.HintTapped) },
            modifier = modifier,
        )
        return
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step1),
        modifier = modifier
            .bringIntoViewRequester(rememberRevealOnce(hint))
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        hint.words.forEach { word: ReviewHintWord ->
            MyGameText(
                text = fixedCopyResource(
                    R.string.review_hint_line,
                    "letters" to word.letterCount,
                    "first" to word.firstLetter,
                ),
                style = MyGameTypography.body,
                color = MyGameTheme.colors.ink,
            )
        }
    }
}
