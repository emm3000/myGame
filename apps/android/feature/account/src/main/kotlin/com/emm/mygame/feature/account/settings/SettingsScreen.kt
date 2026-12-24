package com.emm.mygame.feature.account.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.control.MyGameInlineAlert
import com.emm.mygame.core.designsystem.control.MyGameTextLink
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.ui.rememberRevealOnce
import com.emm.mygame.feature.account.R
import com.emm.mygame.feature.account.scaffold.ScaffoldChoice

@Composable
internal fun SettingsScreen(
    state: SettingsUiState,
    onIntent: (SettingsIntent) -> Unit,
    onNotificationSettingsOpen: () -> Unit,
    modifier: Modifier = Modifier,
    themeChoice: @Composable () -> Unit = {},
    talkCount: @Composable () -> Unit = {},
    emailNotice: @Composable () -> Unit = {},
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step5),
        modifier = modifier
            .fillMaxSize()
            .background(MyGameTheme.colors.surface)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(
                start = MyGameSpacing.step5,
                end = MyGameSpacing.step5,
                top = MyGameSpacing.step4,
                bottom = MyGameSpacing.step8,
            ),
    ) {
        MyGameText(
            text = stringResource(R.string.settings_title),
            style = MyGameTypography.headline,
            color = MyGameTheme.colors.ink,
            modifier = Modifier.semantics { heading() },
        )
        if (state.reminder.isOffered) ReminderOffer(isEnabled = !state.isSigningOut, onIntent = onIntent)
        themeChoice()
        talkCount()
        ScaffoldSetting(state = state, onIntent = onIntent)
        ReminderSetting(
            reminder = state.reminder,
            isEnabled = !state.isSigningOut,
            onIntent = onIntent,
            onNotificationSettingsOpen = onNotificationSettingsOpen,
        )
        SignOut(isBusy = state.isSigningOut, onIntent = onIntent)
        emailNotice()
    }
}

@Composable
private fun SignOut(isBusy: Boolean, onIntent: (SettingsIntent) -> Unit, modifier: Modifier = Modifier) {
    MyGameTextLink(
        label = stringResource(R.string.settings_sign_out),
        isBusy = isBusy,
        busyDescription = stringResource(R.string.settings_waiting),
        onClick = { onIntent(SettingsIntent.SignOutTapped) },
        modifier = modifier,
    )
}

@Composable
private fun ReminderOffer(isEnabled: Boolean, onIntent: (SettingsIntent) -> Unit, modifier: Modifier = Modifier) {
    MyGameTextLink(
        label = stringResource(R.string.settings_reminder_offer),
        onClick = { onIntent(SettingsIntent.ReminderSwitched(isOn = true)) },
        modifier = modifier,
        isEnabled = isEnabled,
    )
}

@Composable
private fun ScaffoldSetting(
    state: SettingsUiState,
    onIntent: (SettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step2), modifier = modifier) {
        ScaffoldChoice(
            picked = state.shown,
            isEnabled = !state.isSigningOut && !state.isSaving,
            onPick = { scaffold: PlayerScaffold -> onIntent(SettingsIntent.ScaffoldPicked(scaffold)) },
        )
        MyGameText(
            text = stringResource(R.string.settings_cards_kept),
            style = MyGameTypography.caption,
            color = MyGameTheme.colors.inkMuted,
        )
        ChangeLine(change = state.change)
    }
}

@Composable
private fun ChangeLine(change: SettingsUiState.Change, modifier: Modifier = Modifier) {
    val revealed: Modifier = modifier.bringIntoViewRequester(rememberRevealOnce(change))
    when (change) {
        SettingsUiState.Change.Untouched -> Unit
        is SettingsUiState.Change.Saving -> ChangeNote(text = stringResource(R.string.settings_saving), revealed)
        SettingsUiState.Change.Saved -> ChangeNote(text = stringResource(R.string.settings_saved), revealed)
        SettingsUiState.Change.Refused, SettingsUiState.Change.Unreachable ->
            MyGameInlineAlert(message = stringResource(R.string.settings_unreachable), modifier = revealed)
    }
}

@Composable
private fun ChangeNote(text: String, modifier: Modifier = Modifier) {
    MyGameText(
        text = text,
        style = MyGameTypography.body,
        color = MyGameTheme.colors.ink,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}
