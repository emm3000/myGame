package com.emm.mygame.feature.school.words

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
    walk: LessonWalk,
    navigation: LessonWordsNavigation,
    rememberRecordAsk: @Composable (onAnswer: (Boolean) -> Unit) -> () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LessonWordsViewModel = koinViewModel { parametersOf(walk) },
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
                    LessonWordsEffect.NoTown -> currentNavigation.onNoTown()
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
        onIntent = viewModel::onIntent,
        onWayOn = { wayOn: LessonWordsUiState.WayOn ->
            when (wayOn) {
                is LessonWordsUiState.WayOn.Lesson -> navigation.onLessonOpen(wayOn.lesson, walk.opened)
                LessonWordsUiState.WayOn.Reviews -> navigation.onReviewsOpen()
            }
        },
        onDone = navigation.onDone,
        modifier = modifier,
    )
}
