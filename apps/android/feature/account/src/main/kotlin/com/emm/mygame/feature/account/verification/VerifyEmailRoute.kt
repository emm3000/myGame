package com.emm.mygame.feature.account.verification

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.mygame.core.model.account.EmailVerificationToken
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun VerifyEmailRoute(
    token: EmailVerificationToken?,
    onTodayOpen: () -> Unit,
    onSignInOpen: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VerifyEmailViewModel = koinViewModel { parametersOf(token) },
) {
    val state: VerifyEmailUiState by viewModel.state.collectAsStateWithLifecycle()
    VerifyEmailScreen(
        state = state,
        onIntent = viewModel::onIntent,
        onTodayOpen = onTodayOpen,
        onSignInOpen = onSignInOpen,
        modifier = modifier,
    )
}
