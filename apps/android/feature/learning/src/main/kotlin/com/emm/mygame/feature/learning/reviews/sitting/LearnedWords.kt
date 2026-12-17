package com.emm.mygame.feature.learning.reviews.sitting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.art.MyGameAchievement
import com.emm.mygame.core.designsystem.text.MyGameSectionTitle
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.feature.learning.R
import com.emm.mygame.feature.learning.reviews.ReviewUiState

@Composable
internal fun LearnedWords(sitting: ReviewUiState.SittingEnd, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step3), modifier = modifier) {
        MyGameSectionTitle(label = chromeResource(R.string.review_end_learned))
        sitting.learned.forEach { learned: ReviewUiState.LearnedWord -> LearnedWordBlock(learned = learned) }
    }
}

@Composable
private fun LearnedWordBlock(learned: ReviewUiState.LearnedWord, modifier: Modifier = Modifier) {
    MyGameAchievement(modifier = modifier.semantics(mergeDescendants = true) {}) {
        MyGameText(
            text = englishTextOf(learned.word),
            style = MyGameTypography.title,
            color = MyGameTheme.colors.onBlock,
        )
        learned.sentence?.let { sentence: List<KeepGoingSpan> ->
            MyGameText(
                text = markedSentenceOf(sentence),
                style = MyGameTypography.reading,
                color = MyGameTheme.colors.onBlock,
            )
        }
    }
}
