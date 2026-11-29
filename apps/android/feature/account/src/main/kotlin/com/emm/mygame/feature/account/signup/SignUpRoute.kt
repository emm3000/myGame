package com.emm.mygame.feature.account.signup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.mygame.core.model.account.PlayerScaffold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun SignUpRoute(
    onSignedIn: () -> Unit,
    onSignInOpen: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SignUpViewModel = signUpViewModel(),
) {
    val state: SignUpUiState by viewModel.state.collectAsStateWithLifecycle()
    val currentOnSignedIn: () -> Unit by rememberUpdatedState(onSignedIn)
    LaunchedEffect(viewModel) {
        withContext(Dispatchers.Main.immediate) {
            viewModel.effects.collect { effect: SignUpEffect ->
                when (effect) {
                    SignUpEffect.SignedIn -> currentOnSignedIn()
                }
            }
        }
    }
    SignUpScreen(state = state, onIntent = viewModel::onIntent, onSignInOpen = onSignInOpen, modifier = modifier)
}

@Composable
private fun signUpViewModel(): SignUpViewModel {
    val phoneScaffold: PlayerScaffold = phoneScaffoldOf(LocalConfiguration.current.locales[0])
    return koinViewModel { parametersOf(phoneScaffold) }
}
