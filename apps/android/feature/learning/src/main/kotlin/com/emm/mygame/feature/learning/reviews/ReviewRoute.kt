package com.emm.mygame.feature.learning.reviews

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ReviewRoute(
    onAnswer: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ReviewViewModel = koinViewModel(),
) {
    val state: ReviewUiState by viewModel.state.collectAsStateWithLifecycle()
    val onReviewAnswered: () -> Unit by rememberUpdatedState(onAnswer)
    LaunchedEffect(viewModel) {
        withContext(Dispatchers.Main.immediate) {
            viewModel.effects.collect { effect: ReviewEffect ->
                when (effect) {
                    ReviewEffect.Answered -> onReviewAnswered()
                }
            }
        }
    }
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
