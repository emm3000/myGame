package com.emm.mygame.feature.placement

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PlacementRoute(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlacementViewModel = koinViewModel(),
) {
    val state: PlacementUiState by viewModel.state.collectAsStateWithLifecycle()
    PlacementScreen(
        state = state,
        onIntent = viewModel::onIntent,
        onDone = onDone,
        modifier = modifier,
    )
}
