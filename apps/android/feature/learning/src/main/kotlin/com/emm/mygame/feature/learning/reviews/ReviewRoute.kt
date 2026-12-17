package com.emm.mygame.feature.learning.reviews

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun ReviewRoute(
    dealt: DealtReviews,
    navigation: ReviewNavigation,
    modifier: Modifier = Modifier,
    viewModel: ReviewViewModel = koinViewModel { parametersOf(dealt) },
) {
    val state: ReviewUiState by viewModel.state.collectAsStateWithLifecycle()
    LifecycleStartEffect(viewModel) {
        viewModel.onIntent(ReviewIntent.ScreenShown)
        onStopOrDispose { viewModel.onIntent(ReviewIntent.ScreenHidden) }
    }
    ReviewScreen(
        state = state,
        onIntent = viewModel::onIntent,
        navigation = navigation,
        modifier = modifier,
        dealt = dealt,
    )
}
