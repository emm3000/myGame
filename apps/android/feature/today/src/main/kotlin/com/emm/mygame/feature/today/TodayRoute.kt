package com.emm.mygame.feature.today

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun TodayRoute(
    navigation: TodayNavigation,
    isOpen: () -> Boolean,
    rememberRecordAsk: @Composable (onAnswer: (Boolean) -> Unit) -> () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TodayViewModel = koinViewModel(),
    ring: @Composable () -> Unit = {},
    placement: @Composable () -> Unit = {},
) {
    val state: TodayUiState by viewModel.state.collectAsStateWithLifecycle()
    val askToRecord: () -> Unit = rememberRecordAsk { isGranted: Boolean ->
        viewModel.onIntent(TodayIntent.RecordAnswered(isGranted))
    }
    val currentAsk: () -> Unit by rememberUpdatedState(askToRecord)
    val currentNavigation: TodayNavigation by rememberUpdatedState(navigation)
    LaunchedEffect(viewModel) {
        withContext(Dispatchers.Main.immediate) {
            viewModel.effects.collect { effect: TodayEffect ->
                when (effect) {
                    is TodayEffect.LessonStarted -> currentNavigation.onLessonOpen(effect.lesson)
                    TodayEffect.AskToRecord -> currentAsk()
                    TodayEffect.OpenRecordSettings -> currentNavigation.onRecordSettingsOpen()
                }
            }
        }
    }
    LifecycleStartEffect(viewModel) {
        viewModel.onIntent(TodayIntent.ScreenShown)
        onStopOrDispose { viewModel.onIntent(TodayIntent.ScreenHidden) }
    }
    val currentIsOpen: () -> Boolean by rememberUpdatedState(isOpen)
    DisposableEffect(viewModel, isOpen()) {
        onDispose {
            if (!currentIsOpen()) viewModel.onIntent(TodayIntent.ScreenLeft)
        }
    }
    TodayScreen(
        state = state,
        onIntent = viewModel::onIntent,
        navigation = navigation,
        modifier = modifier,
        ring = ring,
        placement = placement,
    )
}
