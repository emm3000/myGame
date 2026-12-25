package com.emm.mygame.feature.account.signin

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
import org.koin.core.parameter.parametersOf

@Composable
fun SignInRoute(
    isSessionEnded: Boolean,
    onSignedIn: () -> Unit,
    onSignUpOpen: () -> Unit,
    onForgotPasswordOpen: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SignInViewModel = koinViewModel { parametersOf(isSessionEnded) },
) {
    val state: SignInUiState by viewModel.state.collectAsStateWithLifecycle()
    val currentOnSignedIn: () -> Unit by rememberUpdatedState(onSignedIn)
    LifecycleStartEffect(viewModel) {
        viewModel.onIntent(SignInIntent.ScreenShown)
        onStopOrDispose { viewModel.onIntent(SignInIntent.ScreenHidden) }
    }
    LaunchedEffect(viewModel) {
        withContext(Dispatchers.Main.immediate) {
            viewModel.effects.collect { effect: SignInEffect ->
                when (effect) {
                    SignInEffect.SignedIn -> currentOnSignedIn()
                }
            }
        }
    }
    SignInScreen(
        state = state,
        onIntent = viewModel::onIntent,
        onSignUpOpen = onSignUpOpen,
        onForgotPasswordOpen = onForgotPasswordOpen,
        modifier = modifier,
    )
}
