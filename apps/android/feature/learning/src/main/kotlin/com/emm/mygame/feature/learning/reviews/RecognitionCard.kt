package com.emm.mygame.feature.learning.reviews

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.control.MyGameChoiceRow
import com.emm.mygame.core.designsystem.control.MyGameTextLink
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.ReviewChoice
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.core.ui.glossText
import com.emm.mygame.core.ui.toMyGameFrame
import com.emm.mygame.core.ui.voice.ListenButton
import com.emm.mygame.feature.learning.R

@Composable
internal fun RecognitionCard(
    card: ReviewUiState.ReviewCard.Recognition,
    reviewing: ReviewUiState.Reviewing,
    onIntent: (ReviewIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step4), modifier = modifier) {
        ReviewBlock(reviewing = reviewing) {
            if (reviewing.isHeardFirst) {
                HeardPrompt()
            } else {
                CueAndFrame(
                    cue = englishTextOf(card.word),
                    frame = card.frame.toMyGameFrame(),
                    openSpan = card.openSpan,
                    onIntent = onIntent,
                )
            }
        }
        ListenButton(
            canListen = card.listen.canListen,
            isSounding = card.listen.isSounding,
            busyDescription = chromeResource(R.string.review_waiting),
            onListen = { onIntent(ReviewIntent.ListenTapped) },
        )
        if (reviewing.isHeardFirst) {
            MyGameTextLink(
                label = fixedCopyResource(R.string.review_show_sentence),
                onClick = { onIntent(ReviewIntent.ShowTapped) },
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step2)) {
            if (!reviewing.isHeardFirst && !reviewing.isRated) {
                Prompt(text = fixedCopyResource(R.string.review_recognition_prompt))
            }
            Choices(card = card, isLocked = reviewing.isBusy || reviewing.isRated, onIntent = onIntent)
        }
    }
}

@Composable
private fun HeardPrompt(modifier: Modifier = Modifier) {
    MyGameText(
        text = fixedCopyResource(R.string.review_heard_prompt),
        style = MyGameTypography.reading,
        color = MyGameTheme.colors.onBlock,
        modifier = modifier,
    )
}

@Composable
private fun Choices(
    card: ReviewUiState.ReviewCard.Recognition,
    isLocked: Boolean,
    onIntent: (ReviewIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step2),
        modifier = modifier.selectableGroup(),
    ) {
        card.choices.forEach { choice: ReviewChoice ->
            MyGameChoiceRow(
                label = glossText(choice.gloss),
                isChosen = choice.id == card.chosen,
                isEnabled = !isLocked,
                onClick = { onIntent(ReviewIntent.ChoiceChosen(choice.id)) },
            )
        }
    }
}
