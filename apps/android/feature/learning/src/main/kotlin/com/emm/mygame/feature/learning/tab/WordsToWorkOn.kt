package com.emm.mygame.feature.learning.tab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.control.MyGameButton
import com.emm.mygame.core.designsystem.control.MyGameOutlinedDoor
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.text.MyGameSectionTitle
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.keptCountLineOf
import com.emm.mygame.core.ui.rememberPlayerCopy
import com.emm.mygame.feature.learning.R

@Composable
internal fun WordsToWorkOn(
    toWorkOn: ReviewTabUiState.ToWorkOn,
    isMainAction: Boolean,
    onPracticeOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step3), modifier = modifier) {
        if (toWorkOn.words.isNotEmpty()) {
            MyGameSectionTitle(label = chromeResource(R.string.review_tab_to_work_on))
            toWorkOn.words.forEach { missed: ReviewTabUiState.MissedWord -> MissedWordRow(missed) }
            PracticeButton(isMainAction = isMainAction, onClick = onPracticeOpen)
        }
        if (toWorkOn.keptCount > 0) KeptLine(keptCount = toWorkOn.keptCount)
    }
}

@Composable
private fun MissedWordRow(missed: ReviewTabUiState.MissedWord, modifier: Modifier = Modifier) {
    Column(modifier = modifier.semantics(mergeDescendants = true) {}) {
        MyGameText(
            text = englishTextOf(missed.word),
            style = MyGameTypography.heading,
            color = MyGameTheme.colors.ink,
        )
        MyGameText(
            text = rememberPlayerCopy().missedLineOf(missed),
            style = MyGameTypography.body,
            color = MyGameTheme.colors.inkMuted,
        )
    }
}

@Composable
private fun PracticeButton(isMainAction: Boolean, onClick: () -> Unit) {
    val label: MyGameLabel = chromeResource(R.string.review_tab_practice)
    if (isMainAction) {
        MyGameButton(label = label, isBusy = false, busyDescription = label, onClick = onClick)
    } else {
        MyGameOutlinedDoor(label = label, onClick = onClick)
    }
}

@Composable
private fun KeptLine(keptCount: Int, modifier: Modifier = Modifier) {
    MyGameText(
        label = rememberPlayerCopy().keptCountLineOf(keptCount),
        style = MyGameTypography.body,
        color = MyGameTheme.colors.inkMuted,
        modifier = modifier,
    )
}
