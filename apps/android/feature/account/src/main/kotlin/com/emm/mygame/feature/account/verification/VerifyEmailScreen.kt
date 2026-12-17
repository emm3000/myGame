package com.emm.mygame.feature.account.verification

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.control.MyGameErrorBanner
import com.emm.mygame.core.designsystem.control.MyGameInlineAlert
import com.emm.mygame.core.designsystem.control.MyGameTextLink
import com.emm.mygame.core.designsystem.control.MyGameWorkingDots
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.feature.account.R
import com.emm.mygame.feature.account.auth.AuthHeader

@Composable
internal fun VerifyEmailScreen(
    state: VerifyEmailUiState,
    onIntent: (VerifyEmailIntent) -> Unit,
    onTodayOpen: () -> Unit,
    onSignInOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step8),
        modifier = modifier
            .fillMaxSize()
            .background(MyGameTheme.colors.surface)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = MyGameSpacing.step4, end = MyGameSpacing.step4, top = MyGameSpacing.step12)
            .padding(bottom = MyGameSpacing.step8),
    ) {
        AuthHeader(title = stringResource(R.string.verify_email_title))
        Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step4)) {
            when (state) {
                VerifyEmailUiState.Verifying -> Verifying()
                VerifyEmailUiState.Verified -> Verified(onTodayOpen = onTodayOpen)
                VerifyEmailUiState.LinkRefused -> LinkRefused(onSignInOpen = onSignInOpen)
                VerifyEmailUiState.Unexpected -> MyGameErrorBanner(
                    message = stringResource(R.string.verify_email_unexpected),
                    actionLabel = stringResource(R.string.verify_email_retry),
                    onAction = { onIntent(VerifyEmailIntent.RetryTapped) },
                )
            }
        }
    }
}

@Composable
private fun Verifying(modifier: Modifier = Modifier) {
    val inkMuted: Color = MyGameTheme.colors.inkMuted
    Row(
        horizontalArrangement = Arrangement.spacedBy(MyGameSpacing.step2),
        verticalAlignment = Alignment.Top,
        modifier = modifier,
    ) {
        MyGameWorkingDots(tint = inkMuted)
        MyGameText(
            text = stringResource(R.string.verify_email_verifying),
            style = MyGameTypography.body,
            color = inkMuted,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun Verified(onTodayOpen: () -> Unit, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step4), modifier = modifier) {
        MyGameText(
            text = stringResource(R.string.verify_email_verified),
            style = MyGameTypography.body,
            color = MyGameTheme.colors.ink,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        MyGameTextLink(label = stringResource(R.string.verify_email_to_today), onClick = onTodayOpen)
    }
}

@Composable
private fun LinkRefused(onSignInOpen: () -> Unit, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step4), modifier = modifier) {
        MyGameInlineAlert(message = stringResource(R.string.verify_email_link_refused))
        MyGameTextLink(label = stringResource(R.string.verify_email_to_sign_in), onClick = onSignInOpen)
    }
}
