package com.emm.mygame.feature.learning.me

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun MeRoute(
    navigation: MeNavigation,
    modifier: Modifier = Modifier,
    viewModel: MeViewModel = koinViewModel(),
) {
    val state: MeUiState by viewModel.state.collectAsStateWithLifecycle()

    LifecycleStartEffect(viewModel) {
        viewModel.onIntent(MeIntent.ScreenShown)
        onStopOrDispose { viewModel.onIntent(MeIntent.ScreenHidden) }
    }

    MeScreen(state = state, onIntent = viewModel::onIntent, navigation = navigation, modifier = modifier)
}
