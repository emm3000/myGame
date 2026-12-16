package com.emm.mygame.feature.learning.reviews

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ReviewRoute(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ReviewViewModel = koinViewModel(),
) {
    val state: ReviewUiState by viewModel.state.collectAsStateWithLifecycle()
    LifecycleStartEffect(viewModel) {
        viewModel.onIntent(ReviewIntent.ScreenShown)
        onStopOrDispose { viewModel.onIntent(ReviewIntent.ScreenHidden) }
    }
    ReviewScreen(
        state = state,
        onIntent = viewModel::onIntent,
        onDone = onDone,
        modifier = modifier,
    )
}
