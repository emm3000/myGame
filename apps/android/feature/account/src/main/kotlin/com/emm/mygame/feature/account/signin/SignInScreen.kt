package com.emm.mygame.feature.account.signin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.emm.mygame.core.designsystem.control.MyGameButton
import com.emm.mygame.core.designsystem.control.MyGameErrorBanner
import com.emm.mygame.core.designsystem.control.MyGameInlineAlert
import com.emm.mygame.core.designsystem.field.MyGameTextField
import com.emm.mygame.core.designsystem.control.MyGameTextLink
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.account.SignInRefusal
import com.emm.mygame.feature.account.R
import com.emm.mygame.feature.account.auth.AuthBrand
import com.emm.mygame.feature.account.auth.AuthHeader
import com.emm.mygame.feature.account.auth.AuthSwitch

@Composable
internal fun SignInScreen(
    state: SignInUiState,
    onIntent: (SignInIntent) -> Unit,
    onSignUpOpen: () -> Unit,
    onForgotPasswordOpen: () -> Unit,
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
        when (state) {
            SignInUiState.CheckingSession -> CheckingSession()
            SignInUiState.SessionUnreachable -> SessionUnreachable(onIntent = onIntent)
            is SignInUiState.Form -> SignInForm(
                form = state,
                onIntent = onIntent,
                onSignUpOpen = onSignUpOpen,
                onForgotPasswordOpen = onForgotPasswordOpen,
            )
        }
    }
}

@Composable
private fun CheckingSession(modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step8), modifier = modifier) {
        AuthBrand(modifier = Modifier.semantics { heading() })
        MyGameText(
            text = stringResource(R.string.sign_in_checking_session),
            style = MyGameTypography.body,
            color = MyGameTheme.colors.inkMuted,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun SessionUnreachable(onIntent: (SignInIntent) -> Unit, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step8), modifier = modifier) {
        AuthBrand(modifier = Modifier.semantics { heading() })
        UnreachableBanner(onIntent = onIntent)
    }
}

@Composable
private fun SignInForm(
    form: SignInUiState.Form,
    onIntent: (SignInIntent) -> Unit,
    onSignUpOpen: () -> Unit,
    onForgotPasswordOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isSubmitting: Boolean = form.status == SignInUiState.FormStatus.Submitting
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step8), modifier = modifier) {
        AuthHeader(
            title = stringResource(R.string.sign_in_title),
            lead = stringResource(R.string.sign_in_tagline),
        )
        if (form.isSessionEnded) MyGameInlineAlert(message = stringResource(R.string.sign_in_session_ended))
        Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step4)) {
            MyGameTextField(
                value = form.email,
                label = stringResource(R.string.sign_in_email),
                isSecret = false,
                isReadOnly = isSubmitting,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                onValueChange = { email: String -> onIntent(SignInIntent.EmailChanged(email)) },
                contentType = ContentType.EmailAddress,
            )
            MyGameTextField(
                value = form.password,
                label = stringResource(R.string.sign_in_password),
                isSecret = true,
                isReadOnly = isSubmitting,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                onValueChange = { password: String -> onIntent(SignInIntent.PasswordChanged(password)) },
                contentType = ContentType.Password,
            )
            FormStatusMessage(status = form.status, onIntent = onIntent)
            MyGameButton(
                label = stringResource(R.string.sign_in_submit),
                isBusy = isSubmitting,
                busyDescription = stringResource(R.string.sign_in_submitting),
                onClick = { onIntent(SignInIntent.SubmitTapped) },
            )
            MyGameTextLink(
                label = stringResource(R.string.sign_in_forgot_password),
                onClick = { if (form.canSwitchToSignUp) onForgotPasswordOpen() },
            )
            AuthSwitch(
                prompt = stringResource(R.string.sign_in_switch_prompt),
                linkLabel = stringResource(R.string.sign_in_switch_link),
                onClick = { if (form.canSwitchToSignUp) onSignUpOpen() },
            )
        }
    }
}

@Composable
private fun FormStatusMessage(
    status: SignInUiState.FormStatus,
    onIntent: (SignInIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (status) {
        SignInUiState.FormStatus.Idle, SignInUiState.FormStatus.Submitting -> Unit
        is SignInUiState.FormStatus.Refused ->
            MyGameInlineAlert(message = stringResource(refusalMessageOf(status.kind)), modifier = modifier)
        SignInUiState.FormStatus.Unreachable -> UnreachableBanner(onIntent = onIntent, modifier = modifier)
    }
}

@Composable
private fun UnreachableBanner(onIntent: (SignInIntent) -> Unit, modifier: Modifier = Modifier) {
    MyGameErrorBanner(
        message = stringResource(R.string.sign_in_unreachable),
        actionLabel = stringResource(R.string.sign_in_retry),
        onAction = { onIntent(SignInIntent.RetryTapped) },
        modifier = modifier,
    )
}

private fun refusalMessageOf(kind: SignInRefusal): Int = when (kind) {
    SignInRefusal.InvalidCredentials -> R.string.sign_in_refused_invalid_credentials
    SignInRefusal.Unrecognized -> R.string.sign_in_refused_unrecognized
}
