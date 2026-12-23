package com.emm.mygame.feature.account.settings

import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.reminder.StudyReminderChoice

internal val firstReminder: SettingsUiState.Reminder = SettingsUiState.Reminder(
    isOn = StudyReminderChoice.firstChoice.isOn,
    time = StudyReminderChoice.firstChoice.time,
    ask = SettingsUiState.NotificationAsk.Untouched,
    isOffered = false,
)

internal fun settingsOf(
    stored: PlayerScaffold?,
    change: SettingsUiState.Change = SettingsUiState.Change.Untouched,
    reminder: SettingsUiState.Reminder = firstReminder,
    isSigningOut: Boolean = false,
): SettingsUiState = SettingsUiState(stored, change, reminder, isSigningOut)
