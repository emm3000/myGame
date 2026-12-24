package com.emm.mygame.feature.account.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.account.PlayerLanguageReader
import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.account.ScaffoldChangeResult
import com.emm.mygame.core.model.account.SessionRepository
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.reminder.ReminderNotifications
import com.emm.mygame.core.model.reminder.StudyReminderChoice
import com.emm.mygame.core.model.reminder.StudyReminderSettings
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val sessions: SessionRepository,
    private val languages: PlayerLanguageReader,
    private val reminders: StudyReminderSettings,
    private val notifications: ReminderNotifications,
    private val learner: LearnerRepository,
) : ViewModel() {

    private var mayOfferReminder: Boolean = isNothingDue()

    private val _state: MutableStateFlow<SettingsUiState> = MutableStateFlow(
        SettingsUiState(
            stored = languages.scaffold.value,
            change = SettingsUiState.Change.Untouched,
            reminder = reminderAsked(SettingsUiState.NotificationAsk.Untouched),
            isSigningOut = false,
        ),
    )

    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    private val _effects: Channel<SettingsEffect> = Channel(Channel.BUFFERED)

    val effects: Flow<SettingsEffect> = _effects.receiveAsFlow()

    init {
        viewModelScope.launch { languages.scaffold.collect(::holdStored) }
        viewModelScope.launch { reminders.choice.collect { drawReminder(SettingsUiState.NotificationAsk.Untouched) } }
    }

    fun onIntent(intent: SettingsIntent) {
        if (_state.value.isSigningOut) return
        when (intent) {
            is SettingsIntent.ScaffoldPicked -> change(intent.scaffold)
            is SettingsIntent.ReminderSwitched -> switchReminder(intent.isOn)
            is SettingsIntent.NotificationsAnswered -> answerAsk(intent.isGranted)
            is SettingsIntent.ReminderStepped -> stepReminder(intent.step)
            SettingsIntent.ScreenResumed -> drawReminder(shownAsk())
            SettingsIntent.SignOutTapped -> signOut()
        }
    }

    private fun signOut() {
        viewModelScope.coroutineContext.cancelChildren()
        _state.update { current: SettingsUiState -> current.copy(isSigningOut = true) }
        viewModelScope.launch {
            _effects.send(SettingsEffect.SigningOut)
            sessions.signOut()
            _effects.send(SettingsEffect.SignedOut)
        }
    }

    private fun reminderAsked(ask: SettingsUiState.NotificationAsk): SettingsUiState.Reminder {
        val choice: StudyReminderChoice = reminders.choice.value
        val isAllowed: Boolean = notifications.areAllowed
        val isShownOn: Boolean = choice.isOn && isAllowed
        val kept: SettingsUiState.NotificationAsk =
            if (isShownOn) SettingsUiState.NotificationAsk.Untouched else askWhileOff(ask, choice.isOn, isAllowed)
        return SettingsUiState.Reminder(
            isOn = isShownOn,
            time = choice.time,
            ask = kept,
            isOffered = mayOfferReminder && !choice.isOn,
        )
    }

    private fun askWhileOff(
        ask: SettingsUiState.NotificationAsk,
        isChosenOn: Boolean,
        isAllowed: Boolean,
    ): SettingsUiState.NotificationAsk = when {
        ask == SettingsUiState.NotificationAsk.Asking -> ask
        isChosenOn -> SettingsUiState.NotificationAsk.Denied
        isAllowed -> SettingsUiState.NotificationAsk.Untouched
        else -> ask
    }

    private fun shownAsk(): SettingsUiState.NotificationAsk = _state.value.reminder.ask

    private fun drawReminder(ask: SettingsUiState.NotificationAsk) {
        _state.update { current: SettingsUiState -> current.copy(reminder = reminderAsked(ask)) }
    }

    private fun switchReminder(isOn: Boolean) {
        if (shownAsk() == SettingsUiState.NotificationAsk.Asking) return
        if (!isOn) return chooseReminder(isOn = false)
        if (notifications.areAllowed) return chooseReminder(isOn = true)
        if (!notifications.canAsk) return drawReminder(SettingsUiState.NotificationAsk.Denied)
        drawReminder(SettingsUiState.NotificationAsk.Asking)
        _effects.trySend(SettingsEffect.AskNotifications)
    }

    private fun answerAsk(isGranted: Boolean) {
        if (isGranted && notifications.areAllowed) return chooseReminder(isOn = true)
        if (shownAsk() != SettingsUiState.NotificationAsk.Asking) return
        drawReminder(SettingsUiState.NotificationAsk.Denied)
    }

    private fun stepReminder(step: ReminderStep) {
        val choice: StudyReminderChoice = reminders.choice.value
        if (!choice.isOn) return
        reminders.choose(choice.copy(time = choice.time.afterReminderStep(step)))
    }

    private fun isNothingDue(): Boolean =
        learner.learner.value?.let { it.nextStep !is LearnerNextStep.Reviews } == true

    private fun chooseReminder(isOn: Boolean) {
        mayOfferReminder = isNothingDue()
        reminders.choose(reminders.choice.value.copy(isOn = isOn))
        drawReminder(SettingsUiState.NotificationAsk.Untouched)
    }

    private fun holdStored(held: PlayerScaffold?) {
        val stored: PlayerScaffold = held ?: return
        _state.update { current: SettingsUiState -> current.copy(stored = stored) }
    }

    private fun change(scaffold: PlayerScaffold) {
        val shown: SettingsUiState = _state.value
        if (shown.isSaving || scaffold == shown.stored) return
        _state.value = shown.copy(change = SettingsUiState.Change.Saving(scaffold))
        viewModelScope.launch {
            answered(sessions.changeScaffold(scaffold))
        }
    }

    private fun answered(answer: ScaffoldChangeResult) {
        _state.update { current: SettingsUiState ->
            current.copy(stored = languages.scaffold.value ?: current.stored, change = changeOf(answer))
        }
    }
}

private fun changeOf(answer: ScaffoldChangeResult): SettingsUiState.Change = when (answer) {
    is ScaffoldChangeResult.Changed -> savedOf(answer.player.scaffold)
    ScaffoldChangeResult.Refused -> SettingsUiState.Change.Refused
    ScaffoldChangeResult.Unreachable -> SettingsUiState.Change.Unreachable
}

private fun savedOf(answered: PlayerScaffold?): SettingsUiState.Change =
    if (answered == null) SettingsUiState.Change.Unreachable else SettingsUiState.Change.Saved
