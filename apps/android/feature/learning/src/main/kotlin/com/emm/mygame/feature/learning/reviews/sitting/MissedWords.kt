package com.emm.mygame.feature.learning.reviews.sitting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import com.emm.mygame.core.designsystem.frame.MyGameCard
import com.emm.mygame.core.designsystem.frame.MyGameHairline
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.text.MyGameSectionTitle
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.text.spokenText
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.core.projection.FinishClock
import com.emm.mygame.core.projection.finishClockOf
import com.emm.mygame.core.ui.PlayerCopy
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.core.ui.rememberPlayerCopy
import com.emm.mygame.core.ui.toMyGameSupport
import com.emm.mygame.feature.learning.R
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import com.emm.mygame.feature.learning.words.markedSentenceOf
import java.time.ZoneId

@Composable
internal fun MissedWords(sitting: ReviewUiState.SittingEnd, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step3), modifier = modifier) {
        MyGameSectionTitle(text = fixedCopyResource(R.string.review_end_missed))
        MyGameCard {
            sitting.missed.forEachIndexed { index: Int, missed: ReviewUiState.MissedWord ->
                if (index > 0) MyGameHairline()
                MissedWordRow(missed = missed)
            }
        }
    }
}

@Composable
private fun MissedWordRow(missed: ReviewUiState.MissedWord, modifier: Modifier = Modifier) {
    val drawnHeight: MutableIntState = remember { mutableIntStateOf(0) }
    val heldHeight: Dp = with(LocalDensity.current) { drawnHeight.intValue.toDp() }
    Column(
        verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step1),
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { drawn: IntSize -> drawnHeight.intValue = drawn.height }
            .heightIn(min = heldHeight)
            .padding(vertical = MyGameSpacing.step3)
            .semantics(mergeDescendants = true) { },
    ) {
        missed.word?.let { word: String ->
            MyGameText(
                text = englishTextOf(word),
                style = MyGameTypography.title,
                color = MyGameTheme.colors.ink,
            )
        }
        MyGameText(text = missed.meaning(), style = MyGameTypography.body, color = MyGameTheme.colors.ink)
        missed.shown?.let { shown: ReviewUiState.ShownWord ->
            MyGameText(
                text = markedSentenceOf(shown.sentence),
                style = MyGameTypography.reading,
                color = MyGameTheme.colors.ink,
            )
        }
        MyGameText(
            label = rememberPlayerCopy().returnOf(missed),
            style = MyGameTypography.caption,
            color = MyGameTheme.colors.inkMuted,
        )
    }
}

private fun ReviewUiState.MissedWord.meaning(): AnnotatedString {
    val sent: LearnerWords.Meaning = shown?.meaning ?: return AnnotatedString(gloss)
    return WordSupport(shown = WordSupport.Shown.Beside, text = sent.text, language = sent.language)
        .toMyGameSupport()
        .spokenText()
}

private fun PlayerCopy.returnOf(missed: ReviewUiState.MissedWord): MyGameLabel {
    val due: FinishClock = finishClockOf(missed.dueAt, missed.remaining, ZoneId.systemDefault())
    return chrome {
        val clock: String = clockLabelOf(
            due,
            tomorrow = R.string.review_end_returns_tomorrow,
            later = R.string.review_end_returns_day,
        )
        text(R.string.review_end_returns, "when" to clock)
    }
}
