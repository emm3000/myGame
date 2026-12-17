package com.emm.mygame.feature.learning.reviews.sitting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.text.MyGameSectionTitle
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.feature.learning.R
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import com.emm.mygame.feature.learning.words.LearnedWord
import com.emm.mygame.feature.learning.words.LearnedWordBlock

@Composable
internal fun LearnedWords(sitting: ReviewUiState.SittingEnd, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step3), modifier = modifier) {
        MyGameSectionTitle(label = chromeResource(R.string.review_end_learned))
        sitting.learned.forEach { learned: LearnedWord -> LearnedWordBlock(learned = learned) }
    }
}
