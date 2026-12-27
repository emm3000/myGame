package com.emm.mygame.feature.learning.reviews

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.core.ui.glossText
import com.emm.mygame.core.ui.toMyGameFrame
import com.emm.mygame.feature.learning.R
import com.emm.mygame.feature.learning.reviews.sentence.SentenceListen
import com.emm.mygame.feature.learning.reviews.sentence.WholeFrame

@Composable
internal fun RecallCard(
    card: ReviewUiState.ReviewCard.Recall,
    reviewing: ReviewUiState.Reviewing,
    onIntent: (ReviewIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val verdictFrame: String? = reviewing.verdictFrame
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step4), modifier = modifier) {
        ReviewBlock(reviewing = reviewing) {
            if (verdictFrame == null) {
                CueAndFrame(
                    cue = glossText(card.gloss),
                    frame = card.gappedFrame.toMyGameFrame(),
                    openSpan = card.openSpan,
                    onIntent = onIntent,
                )
            } else {
                Cue(cue = glossText(card.gloss))
                WholeFrame(frame = englishTextOf(verdictFrame))
            }
        }
        if (verdictFrame != null) SentenceListen(listen = card.listen, onIntent = onIntent)
        if (!reviewing.isRated) Prompt(text = fixedCopyResource(R.string.review_recall_prompt))
        RecallField(
            typed = card.typed,
            isReadOnly = !reviewing.isWritable,
            isBusy = reviewing.isBusy,
            goIntent = reviewing.goIntent(),
            onIntent = onIntent,
        )
    }
}
