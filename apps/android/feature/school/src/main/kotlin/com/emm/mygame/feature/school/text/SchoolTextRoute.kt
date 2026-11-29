package com.emm.mygame.feature.school.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.mygame.core.model.learning.TextId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun SchoolTextRoute(
    text: TextId,
    onNoTown: () -> Unit,
    onSchoolOpen: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SchoolTextViewModel = koinViewModel { parametersOf(text) },
) {
    val state: SchoolTextUiState by viewModel.state.collectAsStateWithLifecycle()
    val currentOnNoTown: () -> Unit by rememberUpdatedState(onNoTown)
    LaunchedEffect(viewModel) {
        withContext(Dispatchers.Main.immediate) {
            viewModel.effects.collect { effect: SchoolTextEffect ->
                when (effect) {
                    SchoolTextEffect.NoTown -> currentOnNoTown()
                }
            }
        }
    }
    SchoolTextScreen(
        state = state,
        onIntent = viewModel::onIntent,
        onSchoolOpen = onSchoolOpen,
        modifier = modifier,
    )
}
