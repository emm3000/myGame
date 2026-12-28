package com.emm.mygame.feature.learning.call

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Instant

@Composable
fun CallRoute(
    serverNow: () -> Instant?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CallViewModel = koinViewModel(),
) {
    val state: CallUiState by viewModel.state.collectAsStateWithLifecycle()
    val currentOnClose: () -> Unit by rememberUpdatedState(onClose)
    LaunchedEffect(viewModel) {
        withContext(Dispatchers.Main.immediate) {
            viewModel.effects.collect { effect: CallEffect ->
                when (effect) {
                    CallEffect.Left -> currentOnClose()
                }
            }
        }
    }
    BackHandler(enabled = state is CallUiState.Ongoing) {
        viewModel.onIntent(CallIntent.HangUpTapped)
    }
    CallScreen(
        state = state,
        serverNow = serverNow,
        onIntent = viewModel::onIntent,
        onClose = onClose,
        modifier = modifier,
    )
}
