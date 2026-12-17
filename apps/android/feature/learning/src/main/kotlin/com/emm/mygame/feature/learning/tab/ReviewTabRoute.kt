package com.emm.mygame.feature.learning.tab

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ReviewTabRoute(
    navigation: ReviewTabNavigation,
    modifier: Modifier = Modifier,
    viewModel: ReviewTabViewModel = koinViewModel(),
) {
    val state: ReviewTabUiState by viewModel.state.collectAsStateWithLifecycle()

    LifecycleStartEffect(viewModel) {
        viewModel.onIntent(ReviewTabIntent.ScreenShown)
        onStopOrDispose { viewModel.onIntent(ReviewTabIntent.ScreenHidden) }
    }

    ReviewTabScreen(state = state, onIntent = viewModel::onIntent, navigation = navigation, modifier = modifier)
}
