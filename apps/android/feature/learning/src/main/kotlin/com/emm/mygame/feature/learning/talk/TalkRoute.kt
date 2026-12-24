package com.emm.mygame.feature.learning.talk

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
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

@Composable
fun TalkRoute(
    navigation: TalkNavigation,
    rememberRecordAsk: @Composable (onAnswer: (Boolean) -> Unit) -> () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TalkViewModel = koinViewModel(),
) {
    val state: TalkUiState by viewModel.state.collectAsStateWithLifecycle()
    val askToRecord: () -> Unit = rememberRecordAsk { isGranted: Boolean ->
        viewModel.onIntent(TalkIntent.RecordAnswered(isGranted))
    }
    val currentAsk: () -> Unit by rememberUpdatedState(askToRecord)
    val currentNavigation: TalkNavigation by rememberUpdatedState(navigation)
    LaunchedEffect(viewModel) {
        withContext(Dispatchers.Main.immediate) {
            viewModel.effects.collect { effect: TalkEffect ->
                when (effect) {
                    TalkEffect.AskToRecord -> currentAsk()
                    TalkEffect.OpenRecordSettings -> currentNavigation.onRecordSettingsOpen()
                    TalkEffect.Left -> currentNavigation.onClose()
                }
            }
        }
    }
    val activity: Activity? = LocalActivity.current
    LifecycleStartEffect(viewModel, activity) {
        viewModel.onIntent(TalkIntent.ScreenShown)
        onStopOrDispose {
            val isRebuilding: Boolean = activity?.isChangingConfigurations == true
            viewModel.onIntent(if (isRebuilding) TalkIntent.ScreenRebuilding else TalkIntent.ScreenHidden)
        }
    }
    BackHandler(enabled = (state as? TalkUiState.Taking)?.hasKeptTake == true) {
        viewModel.onIntent(TalkIntent.CloseTapped)
    }
    TalkScreen(state = state, onIntent = viewModel::onIntent, modifier = modifier)
}
