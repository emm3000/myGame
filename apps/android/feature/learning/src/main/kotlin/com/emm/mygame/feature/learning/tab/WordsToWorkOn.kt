package com.emm.mygame.feature.learning.tab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.control.MyGameButton
import com.emm.mygame.core.designsystem.control.MyGameErrorBanner
import com.emm.mygame.core.designsystem.control.MyGameOutlinedDoor
import com.emm.mygame.core.designsystem.frame.MyGameNeverShorter
import com.emm.mygame.core.designsystem.frame.MyGameSkeleton
import com.emm.mygame.core.designsystem.frame.MyGameSkeletonBlocks
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.text.MyGameSectionTitle
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.theme.MyGameSizes
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.core.ui.rememberPlayerCopy
import com.emm.mygame.core.ui.rememberRevealOnce
import com.emm.mygame.feature.learning.R

@Composable
internal fun WordsToWorkOn(
    toWorkOn: ReviewTabUiState.ToWorkOn,
    isMainAction: Boolean,
    onPracticeOpen: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isRetried: Boolean by remember { mutableStateOf(false) }
    val isAnswered: Boolean = toWorkOn is ReviewTabUiState.ToWorkOn.Listed
    LaunchedEffect(isAnswered) { if (isAnswered) isRetried = false }
    MyGameNeverShorter(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step3)) {
            if (!toWorkOn.isKeptCountAlone()) MyGameSectionTitle(label = chromeResource(R.string.review_tab_to_work_on))
            MyGameSkeleton(
                isLoading = toWorkOn == ReviewTabUiState.ToWorkOn.Reading,
                loadingLabel = chromeResource(R.string.me_loading).spoken,
                blocks = wordsBlocks,
            ) {
                when (toWorkOn) {
                    ReviewTabUiState.ToWorkOn.Reading -> Unit
                    ReviewTabUiState.ToWorkOn.Unreachable -> UnreachableWords(
                        isRetried = isRetried,
                        onRetry = {
                            isRetried = true
                            onRetry()
                        },
                    )
                    is ReviewTabUiState.ToWorkOn.Listed ->
                        ListedWords(listed = toWorkOn, isMainAction = isMainAction, onPracticeOpen = onPracticeOpen)
                }
            }
        }
    }
}

@Composable
private fun UnreachableWords(isRetried: Boolean, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val isFailedAgain: Boolean = remember { isRetried }
    val revealed: Modifier =
        if (isFailedAgain) modifier.bringIntoViewRequester(rememberRevealOnce(Unit)) else modifier
    MyGameErrorBanner(
        message = fixedCopyResource(R.string.review_unreachable),
        actionLabel = chromeResource(R.string.review_retry),
        onAction = onRetry,
        modifier = revealed,
    )
}

@Composable
private fun ListedWords(
    listed: ReviewTabUiState.ToWorkOn.Listed,
    isMainAction: Boolean,
    onPracticeOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step3), modifier = modifier) {
        if (listed.words.isNotEmpty()) {
            listed.words.forEach { missed: ReviewTabUiState.MissedWord -> MissedWordRow(missed) }
            PracticeButton(isMainAction = isMainAction, onClick = onPracticeOpen)
        }
        if (listed.keptCount > 0) KeptLine(listed = listed)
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
    val label: MyGameLabel = chromeResource(R.string.review_practice)
    if (isMainAction) {
        MyGameButton(label = label, isBusy = false, busyDescription = label, onClick = onClick)
    } else {
        MyGameOutlinedDoor(label = label, onClick = onClick)
    }
}

@Composable
private fun KeptLine(listed: ReviewTabUiState.ToWorkOn.Listed, modifier: Modifier = Modifier) {
    MyGameText(
        label = rememberPlayerCopy().keptLineOf(listed),
        style = MyGameTypography.body,
        color = MyGameTheme.colors.inkMuted,
        modifier = modifier,
    )
}

private fun ReviewTabUiState.ToWorkOn.isKeptCountAlone(): Boolean =
    this is ReviewTabUiState.ToWorkOn.Listed && words.isEmpty()

private val wordsBlocks: MyGameSkeletonBlocks = MyGameSkeletonBlocks(listOf(MyGameSizes.placeCard))
