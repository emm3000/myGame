package com.emm.mygame.feature.school.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.mygame.core.model.learning.TextId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun SchoolTextRoute(
    text: TextId,
    navigation: SchoolTextNavigation,
    rememberRecordAsk: @Composable (onAnswer: (Boolean) -> Unit) -> () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SchoolTextViewModel = koinViewModel { parametersOf(text) },
) {
    val state: SchoolTextUiState by viewModel.state.collectAsStateWithLifecycle()
    val askToRecord: () -> Unit = rememberRecordAsk { isGranted: Boolean ->
        viewModel.onIntent(SchoolTextIntent.RecordAnswered(isGranted))
    }
    val currentAsk: () -> Unit by rememberUpdatedState(askToRecord)
    val currentNavigation: SchoolTextNavigation by rememberUpdatedState(navigation)
    LaunchedEffect(viewModel) {
        withContext(Dispatchers.Main.immediate) {
            viewModel.effects.collect { effect: SchoolTextEffect ->
                when (effect) {
                    SchoolTextEffect.NoTown -> currentNavigation.onNoTown()
                    SchoolTextEffect.AskToRecord -> currentAsk()
                    SchoolTextEffect.OpenRecordSettings -> currentNavigation.onRecordSettingsOpen()
                }
            }
        }
    }
    LifecycleStartEffect(viewModel) {
        viewModel.onIntent(SchoolTextIntent.ScreenShown)
        onStopOrDispose { viewModel.onIntent(SchoolTextIntent.ScreenHidden) }
    }
    SchoolTextScreen(
        state = state,
        onIntent = viewModel::onIntent,
        onSchoolOpen = navigation.onSchoolOpen,
        modifier = modifier,
    )
}
