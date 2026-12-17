package com.emm.mygame.feature.lessons.words

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun LessonWordsRoute(
    visit: LessonVisit,
    navigation: LessonWordsNavigation,
    rememberRecordAsk: @Composable (onAnswer: (Boolean) -> Unit) -> () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LessonWordsViewModel = koinViewModel { parametersOf(visit) },
) {
    val state: LessonWordsUiState by viewModel.state.collectAsStateWithLifecycle()
    val askToRecord: () -> Unit = rememberRecordAsk { isGranted: Boolean ->
        viewModel.onIntent(LessonWordsIntent.RecordAnswered(isGranted))
    }
    val currentAsk: () -> Unit by rememberUpdatedState(askToRecord)
    val currentNavigation: LessonWordsNavigation by rememberUpdatedState(navigation)
    LaunchedEffect(viewModel) {
        withContext(Dispatchers.Main.immediate) {
            viewModel.effects.collect { effect: LessonWordsEffect ->
                when (effect) {
                    LessonWordsEffect.AskToRecord -> currentAsk()
                    LessonWordsEffect.OpenRecordSettings -> currentNavigation.onRecordSettingsOpen()
                }
            }
        }
    }
    LifecycleStartEffect(viewModel) {
        viewModel.onIntent(LessonWordsIntent.ScreenShown)
        onStopOrDispose { viewModel.onIntent(LessonWordsIntent.ScreenHidden) }
    }
    LessonWordsScreen(
        state = state,
        visit = visit,
        onIntent = viewModel::onIntent,
        onReviewsOpen = navigation.onReviewsOpen,
        onHomeOpen = navigation.onHomeOpen,
        onClose = navigation.onClose,
        modifier = modifier,
    )
}
