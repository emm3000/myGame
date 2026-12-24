package com.emm.mygame.feature.account.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.mygame.core.model.learning.talk.TalkPeriod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingsRoute(
    rememberNotificationAsk: @Composable (onAnswer: (Boolean) -> Unit) -> () -> Unit,
    navigation: SettingsNavigation,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel(),
    talkCountViewModel: TalkCountViewModel = koinViewModel(),
) {
    val state: SettingsUiState by viewModel.state.collectAsStateWithLifecycle()
    val talkCount: TalkCountUiState by talkCountViewModel.state.collectAsStateWithLifecycle()
    val askNotifications: () -> Unit = rememberNotificationAsk { isGranted: Boolean ->
        viewModel.onIntent(SettingsIntent.NotificationsAnswered(isGranted))
    }
    val currentAsk: () -> Unit by rememberUpdatedState(askNotifications)
    val currentNavigation: SettingsNavigation by rememberUpdatedState(navigation)
    LaunchedEffect(viewModel) {
        withContext(Dispatchers.Main.immediate) {
            viewModel.effects.collect { effect: SettingsEffect ->
                when (effect) {
                    SettingsEffect.AskNotifications -> currentAsk()
                    SettingsEffect.SigningOut -> currentNavigation.onSigningOut()
                    SettingsEffect.SignedOut -> currentNavigation.onSignedOut()
                }
            }
        }
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.onIntent(SettingsIntent.ScreenResumed)
        onPauseOrDispose {}
    }
    val talksRead: TalkCountUiState.Read = talkCount as? TalkCountUiState.Read ?: return
    SettingsScreen(
        state = state,
        onIntent = viewModel::onIntent,
        onNotificationSettingsOpen = navigation.onNotificationSettingsOpen,
        modifier = modifier,
        themeChoice = { ThemeChoiceRoute() },
        talkCount = { talksRead.period?.let { period: TalkPeriod -> TalkCountLine(period) } },
        emailNotice = { EmailNoticeRoute() },
    )
}
