package com.emm.mygame.feature.account.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.PreviewMyGame
import com.emm.mygame.core.model.account.PlayerScaffold
import java.time.LocalTime

private val previewReminder: SettingsUiState.Reminder = SettingsUiState.Reminder(
    isOn = true,
    time = LocalTime.of(19, 0),
    ask = SettingsUiState.NotificationAsk.Untouched,
    isOffered = false,
)

private val previewReminderOff: SettingsUiState.Reminder = previewReminder.copy(isOn = false)

private fun previewOf(
    stored: PlayerScaffold?,
    change: SettingsUiState.Change,
    reminder: SettingsUiState.Reminder,
): SettingsUiState = SettingsUiState(stored, change, reminder, isSigningOut = false)

private class SettingsUiStates : PreviewParameterProvider<SettingsUiState> {

    override val values: Sequence<SettingsUiState> = sequenceOf(
        previewOf(PlayerScaffold.Spanish, SettingsUiState.Change.Untouched, previewReminder),
        previewOf(
            PlayerScaffold.Spanish,
            SettingsUiState.Change.Saving(PlayerScaffold.None),
            previewReminder,
        ),
        previewOf(PlayerScaffold.None, SettingsUiState.Change.Saved, previewReminder),
        previewOf(PlayerScaffold.Spanish, SettingsUiState.Change.Refused, previewReminder),
        previewOf(PlayerScaffold.Spanish, SettingsUiState.Change.Unreachable, previewReminder),
        previewOf(PlayerScaffold.Spanish, SettingsUiState.Change.Untouched, previewReminderOff),
        previewOf(
            PlayerScaffold.Spanish,
            SettingsUiState.Change.Untouched,
            previewReminderOff.copy(ask = SettingsUiState.NotificationAsk.Asking),
        ),
        previewOf(
            PlayerScaffold.Spanish,
            SettingsUiState.Change.Untouched,
            previewReminderOff.copy(ask = SettingsUiState.NotificationAsk.Denied),
        ),
        previewOf(stored = null, SettingsUiState.Change.Untouched, previewReminder),
    )
}

@PreviewMyGame
@Composable
private fun SettingsScreenPreview(@PreviewParameter(SettingsUiStates::class) state: SettingsUiState) {
    MyGamePreviewSurface {
        SettingsScreen(state = state, onIntent = {}, onNotificationSettingsOpen = {})
    }
}
