package com.emm.mygame.feature.learning.call

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
import com.emm.mygame.core.ui.R as CoreUiR

@Composable
internal fun CallScreen(
    state: CallUiState,
    onIntent: (CallIntent) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MyGameTheme.colors.surface)
            .safeDrawingPadding(),
    ) {
        MyGameCloseButton(
            label = fixedCopyResource(CoreUiR.string.ui_lesson_close),
            onClick = onClose,
            modifier = Modifier.padding(horizontal = MyGameSpacing.step4),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MyGameSpacing.step5, vertical = MyGameSpacing.step4),
        ) {
            MyGameSkeleton(
                isLoading = state == CallUiState.Loading,
                loadingLabel = chromeResource(R.string.me_loading).spoken,
                blocks = callBlocks,
                isLabelDrawn = false,
            ) {
                CallPage(state = state, onIntent = onIntent, onClose = onClose)
            }
        }
    }
}

@Composable
private fun CallPage(state: CallUiState, onIntent: (CallIntent) -> Unit, onClose: () -> Unit) {
    when (state) {
        CallUiState.Loading, is CallUiState.Answered -> Unit
        CallUiState.Unreachable -> MyGameErrorBanner(
            message = fixedCopyResource(R.string.review_unreachable),
            actionLabel = chromeResource(R.string.review_retry),
            onAction = { onIntent(CallIntent.RetryTapped) },
        )
        is CallUiState.Refused -> CallRefusalLine(refusal = state.refusal)
        is CallUiState.Offered -> CallOffer(
            offered = state,
            onAnswer = { onIntent(CallIntent.AnswerTapped) },
            onNotNow = onClose,
        )
    }
}

private val callBlocks: MyGameSkeletonBlocks = MyGameSkeletonBlocks(
    listOf(MyGameSizes.control, MyGameSizes.placeCard, MyGameSizes.thumbnail, MyGameSizes.action),
)
