package com.emm.mygame.feature.learning.reviews.sentence

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.control.MyGameTextLink
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.core.ui.glossText
import com.emm.mygame.core.ui.toMyGameFrame
import com.emm.mygame.feature.learning.R
import com.emm.mygame.feature.learning.reviews.Cue
import com.emm.mygame.feature.learning.reviews.CueAndFrame
import com.emm.mygame.feature.learning.reviews.Prompt
import com.emm.mygame.feature.learning.reviews.ReviewBlock
import com.emm.mygame.feature.learning.reviews.ReviewIntent
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import com.emm.mygame.feature.learning.reviews.goIntent

@Composable
internal fun SentenceCard(
    card: ReviewUiState.ReviewCard.Sentence,
    reviewing: ReviewUiState.Reviewing,
    onIntent: (ReviewIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step4), modifier = modifier) {
        when (val stage: ReviewUiState.SentenceStage = card.stage) {
            ReviewUiState.SentenceStage.Reading ->
                SentenceReading(card = card, reviewing = reviewing, onIntent = onIntent)
            ReviewUiState.SentenceStage.Writing ->
                SentenceWriting(card = card, reviewing = reviewing, onIntent = onIntent)
            is ReviewUiState.SentenceStage.Compared ->
                SentenceCompared(
                    card = card,
                    comparison = stage.comparison,
                    reviewing = reviewing,
                    onIntent = onIntent,
                )
        }
    }
}

@Composable
private fun ColumnScope.SentenceReading(
    card: ReviewUiState.ReviewCard.Sentence,
    reviewing: ReviewUiState.Reviewing,
    onIntent: (ReviewIntent) -> Unit,
) {
    ReviewBlock(reviewing = reviewing) {
        CueAndFrame(
            cue = glossText(card.gloss),
            frame = card.gappedFrame.toMyGameFrame(),
            openSpan = card.openSpan,
            onIntent = onIntent,
        )
    }
    Prompt(text = fixedCopyResource(R.string.review_sentence_read_prompt))
}

@Composable
private fun ColumnScope.SentenceWriting(
    card: ReviewUiState.ReviewCard.Sentence,
    reviewing: ReviewUiState.Reviewing,
    onIntent: (ReviewIntent) -> Unit,
) {
    val verdictFrame: String? = reviewing.verdictFrame
    ReviewBlock(reviewing = reviewing) {
        Cue(cue = glossText(card.gloss))
        if (verdictFrame != null) WholeFrame(frame = englishTextOf(verdictFrame))
    }
    if (verdictFrame != null) SentenceListen(listen = card.listen, onIntent = onIntent)
    if (!reviewing.isRated) Prompt(text = fixedCopyResource(R.string.review_sentence_write_prompt))
    SentenceField(
        typed = card.typed,
        isReadOnly = !reviewing.isWritable,
        isBusy = reviewing.isBusy,
        goIntent = reviewing.goIntent(),
        onIntent = onIntent,
    )
    if (!reviewing.isBusy && !reviewing.isRated) {
        MyGameTextLink(
            label = fixedCopyResource(R.string.review_sentence_read_again),
            onClick = { onIntent(ReviewIntent.ReadAgainTapped) },
        )
    }
}
