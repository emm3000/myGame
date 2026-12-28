package com.emm.mygame.feature.learning.call

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.control.MyGameButton
import com.emm.mygame.core.designsystem.control.MyGameTextLink
import com.emm.mygame.core.designsystem.frame.MyGameSunkenCard
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.call.CallPhrase
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.core.ui.fixedLabel
import com.emm.mygame.core.ui.glossText
import com.emm.mygame.feature.learning.R

@Composable
internal fun CallOffer(
    offered: CallUiState.Offered,
    onAnswer: () -> Unit,
    onNotNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step4), modifier = modifier) {
        MyGameText(
            text = fixedCopyResource(R.string.call_title),
            style = MyGameTypography.headline,
            color = MyGameTheme.colors.ink,
            modifier = Modifier.semantics { heading() },
        )
        MyGameText(
            text = fixedCopyResource(R.string.call_situation),
            style = MyGameTypography.gloss,
            color = MyGameTheme.colors.ink,
        )
        CallPhrases(offered = offered)
        MyGameText(
            text = fixedCopyResource(R.string.call_notice),
            style = MyGameTypography.body,
            color = MyGameTheme.colors.inkMuted,
        )
        MyGameButton(
            label = fixedLabel(R.string.call_answer),
            isBusy = offered.isAnswering,
            busyDescription = chromeResource(R.string.review_waiting),
            onClick = onAnswer,
        )
        MyGameTextLink(label = fixedLabel(R.string.call_not_now), onClick = onNotNow)
    }
}

@Composable
private fun CallPhrases(offered: CallUiState.Offered) {
    MyGameSunkenCard {
        MyGameText(
            text = fixedCopyResource(R.string.call_phrases),
            style = MyGameTypography.label,
            color = MyGameTheme.colors.inkMuted,
        )
        offered.phrases.forEach { phrase: CallPhrase ->
            Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
                MyGameText(
                    text = englishTextOf(phrase.text),
                    style = MyGameTypography.title,
                    color = MyGameTheme.colors.ink,
                )
                MyGameText(
                    text = glossText(phrase.meaning),
                    style = MyGameTypography.body,
                    color = MyGameTheme.colors.inkMuted,
                )
            }
        }
    }
}
