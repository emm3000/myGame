package com.emm.mygame.feature.placement

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PlacementOfferRoute(
    onPlacementOpen: () -> Unit,
    viewModel: PlacementOfferViewModel = koinViewModel(),
    content: @Composable (offer: (@Composable () -> Unit)?) -> Unit,
) {
    val state: PlacementOfferUiState by viewModel.state.collectAsStateWithLifecycle()
    LifecycleStartEffect(viewModel) {
        viewModel.onIntent(PlacementOfferIntent.ScreenShown)
        onStopOrDispose { viewModel.onIntent(PlacementOfferIntent.ScreenHidden) }
    }
    val row: @Composable () -> Unit = { PlacementOfferRow(state = state, onPlacementOpen = onPlacementOpen) }
    content(row.takeIf { state != PlacementOfferUiState.Hidden })
}
