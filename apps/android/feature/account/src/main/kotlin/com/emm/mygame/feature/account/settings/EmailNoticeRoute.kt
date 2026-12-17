package com.emm.mygame.feature.account.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun EmailNoticeRoute(
    modifier: Modifier = Modifier,
    viewModel: EmailNoticeViewModel = koinViewModel(),
) {
    val state: EmailNoticeUiState by viewModel.state.collectAsStateWithLifecycle()
    LifecycleStartEffect(viewModel) {
        viewModel.onIntent(EmailNoticeIntent.ScreenShown)
        onStopOrDispose { viewModel.onIntent(EmailNoticeIntent.ScreenHidden) }
    }
    EmailNoticeScreen(state = state, onIntent = viewModel::onIntent, modifier = modifier)
}
