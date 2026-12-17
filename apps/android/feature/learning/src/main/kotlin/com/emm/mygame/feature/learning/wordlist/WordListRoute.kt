package com.emm.mygame.feature.learning.wordlist

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.mygame.feature.learning.words.WordGroup
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun WordListRoute(
    group: WordGroup,
    modifier: Modifier = Modifier,
    viewModel: WordListViewModel = koinViewModel { parametersOf(group) },
) {
    val state: WordListUiState by viewModel.state.collectAsStateWithLifecycle()

    LifecycleStartEffect(viewModel) {
        viewModel.onIntent(WordListIntent.ScreenShown)
        onStopOrDispose { viewModel.onIntent(WordListIntent.ScreenHidden) }
    }

    WordListScreen(group = group, state = state, onIntent = viewModel::onIntent, modifier = modifier)
}
