package com.emm.mygame.feature.learning.call

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun CallRoute(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CallViewModel = koinViewModel(),
) {
    val state: CallUiState by viewModel.state.collectAsStateWithLifecycle()

    CallScreen(state = state, onIntent = viewModel::onIntent, onClose = onClose, modifier = modifier)
}
