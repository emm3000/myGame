package com.emm.mygame.feature.learning.call

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import com.emm.mygame.core.designsystem.control.MyGameErrorBanner
import com.emm.mygame.core.designsystem.frame.MyGameSkeleton
import com.emm.mygame.core.designsystem.frame.MyGameSkeletonBlocks
import com.emm.mygame.core.designsystem.navigation.MyGameCloseButton
import com.emm.mygame.core.designsystem.theme.MyGameSizes
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.feature.learning.R
import kotlin.time.Instant
import com.emm.mygame.core.ui.R as CoreUiR

@Composable
internal fun CallScreen(
    state: CallUiState,
    serverNow: () -> Instant?,
    onIntent: (CallIntent) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ongoing: CallUiState.Ongoing? = state as? CallUiState.Ongoing
    val leave: () -> Unit = if (state.isCallOpen) ({ onIntent(CallIntent.HangUpTapped) }) else onClose
    val awake: Modifier = if (state.isCallOpen) Modifier.keepScreenOn() else Modifier
    val scroll: ScrollState = remember(ongoing?.line) { ScrollState(initial = 0) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MyGameTheme.colors.surface)
            .safeDrawingPadding()
            .then(awake),
    ) {
        MyGameCloseButton(
            label = fixedCopyResource(CoreUiR.string.ui_lesson_close),
            onClick = leave,
            modifier = Modifier.padding(horizontal = MyGameSpacing.step4),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scroll)
                .padding(horizontal = MyGameSpacing.step5, vertical = MyGameSpacing.step4),
        ) {
            MyGameSkeleton(
                isLoading = state == CallUiState.Loading,
                loadingLabel = chromeResource(R.string.me_loading).spoken,
                blocks = callBlocks,
                isLabelDrawn = false,
            ) {
                CallPage(state = state, serverNow = serverNow, onIntent = onIntent, onLeave = leave)
            }
        }
    }
}

@Composable
private fun CallPage(
    state: CallUiState,
    serverNow: () -> Instant?,
    onIntent: (CallIntent) -> Unit,
    onLeave: () -> Unit,
) {
    when (state) {
        CallUiState.Loading -> Unit
        CallUiState.Unreachable -> MyGameErrorBanner(
            message = fixedCopyResource(R.string.review_unreachable),
            actionLabel = chromeResource(R.string.review_retry),
            onAction = { onIntent(CallIntent.RetryTapped) },
        )
        is CallUiState.Refused -> CallRefusalLine(refusal = state.refusal, serverNow = serverNow)
        is CallUiState.Offered -> CallOffer(
            offered = state,
            onAnswer = { onIntent(CallIntent.AnswerTapped) },
            onNotNow = onLeave,
        )
        is CallUiState.Ongoing -> CallTurn(ongoing = state, serverNow = serverNow, onIntent = onIntent)
        is CallUiState.Ended -> CallEnd(ended = state, onDone = onLeave)
    }
}

private val callBlocks: MyGameSkeletonBlocks = MyGameSkeletonBlocks(
    listOf(MyGameSizes.control, MyGameSizes.placeCard, MyGameSizes.thumbnail, MyGameSizes.action),
)
