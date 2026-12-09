package com.emm.mygame.feature.account.verification

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun VerificationBannerRoute(
    isSessionOpen: Boolean,
    isDrawn: Boolean,
    modifier: Modifier = Modifier,
    viewModel: VerificationBannerViewModel = koinViewModel(),
) {
    val state: VerificationBannerUiState by viewModel.state.collectAsStateWithLifecycle()
    LifecycleStartEffect(viewModel, isSessionOpen) {
        val shown: VerificationBannerIntent =
            if (isSessionOpen) VerificationBannerIntent.ScreenShown else VerificationBannerIntent.SessionClosed
        viewModel.onIntent(shown)
        onStopOrDispose { viewModel.onIntent(VerificationBannerIntent.ScreenHidden) }
    }
    if (!isDrawn) return
    VerificationBannerScreen(state = state, onIntent = viewModel::onIntent, modifier = modifier)
}
