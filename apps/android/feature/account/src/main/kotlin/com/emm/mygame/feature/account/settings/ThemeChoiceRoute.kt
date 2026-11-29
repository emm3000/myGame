package com.emm.mygame.feature.account.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ThemeChoiceRoute(
    modifier: Modifier = Modifier,
    viewModel: ThemeChoiceViewModel = koinViewModel(),
) {
    val state: ThemeChoiceUiState by viewModel.state.collectAsStateWithLifecycle()
    ThemeChoiceScreen(state = state, onIntent = viewModel::onIntent, modifier = modifier)
}
