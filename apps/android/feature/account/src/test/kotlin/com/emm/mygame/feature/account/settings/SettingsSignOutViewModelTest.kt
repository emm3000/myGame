package com.emm.mygame.feature.account.settings

import app.cash.turbine.test
import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.reminder.StudyReminderChoice
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakePlayerLanguageReader
import com.emm.mygame.core.testing.FakeReminderNotifications
import com.emm.mygame.core.testing.FakeSessionRepository
import com.emm.mygame.core.testing.FakeStudyReminderSettings
import com.emm.mygame.core.testing.MainDispatcherRule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SettingsSignOutViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val sessions: FakeSessionRepository = FakeSessionRepository()

    private val offReminder: FakeStudyReminderSettings = FakeStudyReminderSettings(StudyReminderChoice.firstChoice)

    private val heldScaffold: MutableStateFlow<PlayerScaffold?> = MutableStateFlow(PlayerScaffold.Spanish)

    private fun loadedSettings(): SettingsViewModel = SettingsViewModel(
        sessions,
        FakePlayerLanguageReader(scaffold = heldScaffold),
        offReminder,
        FakeReminderNotifications(areAllowed = true, canAsk = true),
        FakeLearnerRepository(),
    )

    @Test
    fun `tells the route once that it is signing out while the session ends`() = runTest {
        val viewModel: SettingsViewModel = loadedSettings()

        viewModel.effects.test {
            viewModel.onIntent(SettingsIntent.SignOutTapped)

            assertEquals(SettingsEffect.SigningOut, awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `tells the route it is signing out once however often sign-out is tapped`() = runTest {
        val viewModel: SettingsViewModel = loadedSettings()

        viewModel.effects.test {
            viewModel.onIntent(SettingsIntent.SignOutTapped)
            viewModel.onIntent(SettingsIntent.SignOutTapped)
            runCurrent()

            assertEquals(SettingsEffect.SigningOut, awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `signs out and tells the route`() = runTest {
        val viewModel: SettingsViewModel = loadedSettings()
        sessions.answerSignOut()

        viewModel.effects.test {
            viewModel.onIntent(SettingsIntent.SignOutTapped)

            assertEquals(SettingsEffect.SigningOut, awaitItem())
            assertEquals(SettingsEffect.SignedOut, awaitItem())
        }
    }

    @Test
    fun `keeps the drawn settings while the session ends`() = runTest {
        val viewModel: SettingsViewModel = loadedSettings()
        val drawn: SettingsUiState = viewModel.state.value

        viewModel.onIntent(SettingsIntent.SignOutTapped)

        assertEquals(drawn.copy(isSigningOut = true), viewModel.state.value)
    }

    @Test
    fun `ignores every tap while signing out`() = runTest {
        val viewModel: SettingsViewModel = loadedSettings()
        viewModel.onIntent(SettingsIntent.SignOutTapped)

        viewModel.onIntent(SettingsIntent.ScaffoldPicked(PlayerScaffold.None))
        runCurrent()

        assertEquals(emptyList<PlayerScaffold>(), sessions.scaffoldChanges)
    }

    @Test
    fun `keeps the drawn help language when the sign-out clears the one the phone holds`() = runTest {
        val viewModel: SettingsViewModel = loadedSettings()
        viewModel.onIntent(SettingsIntent.SignOutTapped)

        heldScaffold.value = null
        runCurrent()

        assertEquals(PlayerScaffold.Spanish, viewModel.state.value.shown)
    }

    @Test
    fun `keeps signing out when the reminder changes`() = runTest {
        val viewModel: SettingsViewModel = loadedSettings()
        viewModel.onIntent(SettingsIntent.SignOutTapped)
        val signingOut: SettingsUiState = viewModel.state.value

        offReminder.choose(StudyReminderChoice.firstChoice.copy(isOn = true))
        runCurrent()

        assertEquals(signingOut, viewModel.state.value)
    }
}
