package com.emm.mygame.feature.lessons.text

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
fun LessonsTextRoute(
    text: TextId,
    navigation: LessonsTextNavigation,
    rememberRecordAsk: @Composable (onAnswer: (Boolean) -> Unit) -> () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LessonsTextViewModel = koinViewModel { parametersOf(text) },
) {
    val state: LessonsTextUiState by viewModel.state.collectAsStateWithLifecycle()
    val askToRecord: () -> Unit = rememberRecordAsk { isGranted: Boolean ->
        viewModel.onIntent(LessonsTextIntent.RecordAnswered(isGranted))
    }
    val currentAsk: () -> Unit by rememberUpdatedState(askToRecord)
    val currentNavigation: LessonsTextNavigation by rememberUpdatedState(navigation)
    LaunchedEffect(viewModel) {
        withContext(Dispatchers.Main.immediate) {
            viewModel.effects.collect { effect: LessonsTextEffect ->
                when (effect) {
                    LessonsTextEffect.AskToRecord -> currentAsk()
                    LessonsTextEffect.OpenRecordSettings -> currentNavigation.onRecordSettingsOpen()
                }
            }
        }
    }
    LifecycleStartEffect(viewModel) {
        viewModel.onIntent(LessonsTextIntent.ScreenShown)
        onStopOrDispose { viewModel.onIntent(LessonsTextIntent.ScreenHidden) }
    }
    LessonsTextScreen(
        state = state,
        onIntent = viewModel::onIntent,
        onLessonsOpen = navigation.onLessonsOpen,
        modifier = modifier,
    )
}
