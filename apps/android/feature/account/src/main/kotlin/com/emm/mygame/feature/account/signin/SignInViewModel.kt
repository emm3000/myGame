package com.emm.mygame.feature.account.signin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.account.RestoreResult
import com.emm.mygame.core.model.account.SessionRepository
import com.emm.mygame.core.model.account.SignInResult
import com.emm.mygame.core.model.voice.PhoneRecorder
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SignInViewModel(
    private val sessions: SessionRepository,
    private val recorder: PhoneRecorder,
    private val isSessionEnded: Boolean,
) : ViewModel() {

    private val _state: MutableStateFlow<SignInUiState> = MutableStateFlow(SignInUiState.CheckingSession)

    val state: StateFlow<SignInUiState> = _state.asStateFlow()

    private val _effects: Channel<SignInEffect> = Channel(Channel.BUFFERED)

    val effects: Flow<SignInEffect> = _effects.receiveAsFlow()

    private var hasOpenedHome: Boolean = false

    private var hasLeftForHome: Boolean = false

    init {
        checkSession()
    }

    fun onIntent(intent: SignInIntent) {
        when (intent) {
            SignInIntent.ScreenHidden -> hasLeftForHome = hasOpenedHome
            SignInIntent.ScreenShown -> checkSessionOnReturn()
            is SignInIntent.EmailChanged -> updateForm { copy(email = intent.email) }
            is SignInIntent.PasswordChanged -> updateForm { copy(password = intent.password) }
            SignInIntent.SubmitTapped -> submit()
            SignInIntent.RetryTapped -> retry()
        }
    }

    private fun checkSession() {
        _state.value = SignInUiState.CheckingSession
        viewModelScope.launch {
            when (sessions.restore()) {
                is RestoreResult.SignedIn -> openHome()
                RestoreResult.SignedOut -> openFormWithNoTakes()
                RestoreResult.Unreadable -> _state.value = blankForm()
                RestoreResult.Unreachable -> _state.value = SignInUiState.SessionUnreachable
            }
        }
    }

    private fun checkSessionOnReturn() {
        if (!hasLeftForHome) return
        hasOpenedHome = false
        hasLeftForHome = false
        checkSession()
    }

    private suspend fun openHome() {
        hasOpenedHome = true
        _effects.send(SignInEffect.SignedIn)
    }

    private fun openFormWithNoTakes() {
        recorder.deleteTakes()
        _state.value = blankForm()
    }

    private fun submit() {
        val shown: SignInUiState.Form = _state.value as? SignInUiState.Form ?: return
        if (shown.status == SignInUiState.FormStatus.Submitting) return
        val form: SignInUiState.Form = shown.copy(isSessionEnded = false)
        _state.value = form.copy(status = SignInUiState.FormStatus.Submitting)
        viewModelScope.launch {
            val answer: SignInResult = sessions.signIn(email = form.email, password = form.password)
            when (answer) {
                is SignInResult.SignedIn -> openHome()
                is SignInResult.Refused ->
                    _state.value = form.copy(status = SignInUiState.FormStatus.Refused(answer.kind))
                SignInResult.Unreachable -> _state.value = form.copy(status = SignInUiState.FormStatus.Unreachable)
            }
        }
    }

    private fun retry() {
        when (val shown: SignInUiState = _state.value) {
            SignInUiState.CheckingSession -> Unit
            SignInUiState.SessionUnreachable -> checkSession()
            is SignInUiState.Form -> if (shown.status == SignInUiState.FormStatus.Unreachable) submit()
        }
    }

    private fun updateForm(edit: SignInUiState.Form.() -> SignInUiState.Form) {
        _state.update { current ->
            if (current is SignInUiState.Form && current.status != SignInUiState.FormStatus.Submitting) {
                current.edit()
            } else {
                current
            }
        }
    }

    private fun blankForm(): SignInUiState.Form =
        SignInUiState.Form(
            email = "",
            password = "",
            status = SignInUiState.FormStatus.Idle,
            isSessionEnded = isSessionEnded,
        )
}
