package com.emm.mygame.feature.learning.me

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.text.MyGameSectionTitle
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.feature.learning.R
import com.emm.mygame.feature.learning.words.LearnedWord
import com.emm.mygame.feature.learning.words.LearnedWordBlock

@Composable
internal fun LearnedLast(content: MeUiState.Content, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step3), modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step1)) {
            MyGameSectionTitle(label = chromeResource(R.string.me_learned_last))
            MyGameText(
                text = fixedCopyResource(R.string.me_learned_last_line),
                style = MyGameTypography.body,
                color = MyGameTheme.colors.inkMuted,
            )
        }
        content.learnedLast.forEach { learned: LearnedWord -> LearnedWordBlock(learned = learned) }
    }
}
