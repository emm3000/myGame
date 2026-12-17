package com.emm.mygame.feature.learning.words

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.art.MyGameAchievement
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.KeepGoingSpan

@Composable
internal fun LearnedWordBlock(learned: LearnedWord, modifier: Modifier = Modifier) {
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
