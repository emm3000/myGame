package com.emm.mygame.feature.account.password

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.mygame.core.model.account.PasswordResetToken
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun ResetPasswordRoute(
    token: PasswordResetToken?,
    onSignInOpen: () -> Unit,
    onForgotPasswordOpen: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ResetPasswordViewModel = koinViewModel { parametersOf(token) },
) {
    val state: ResetPasswordUiState by viewModel.state.collectAsStateWithLifecycle()
    ResetPasswordScreen(
        state = state,
        onIntent = viewModel::onIntent,
        onSignInOpen = onSignInOpen,
        onForgotPasswordOpen = onForgotPasswordOpen,
        modifier = modifier,
    )
}
