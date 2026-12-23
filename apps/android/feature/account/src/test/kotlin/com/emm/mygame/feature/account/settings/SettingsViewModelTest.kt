package com.emm.mygame.feature.account.settings

import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.account.ScaffoldChangeResult
import com.emm.mygame.core.model.account.SignedInPlayer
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

class SettingsViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val sessions: FakeSessionRepository = FakeSessionRepository()

    private val playerScaffold: MutableStateFlow<PlayerScaffold?> = MutableStateFlow(null)

    private val reminders: FakeStudyReminderSettings = FakeStudyReminderSettings(StudyReminderChoice.firstChoice)

    private val notifications: FakeReminderNotifications = FakeReminderNotifications(areAllowed = false, canAsk = true)

    private val learners: FakeLearnerRepository = FakeLearnerRepository()

    @Test
    fun `draws the stored scaffold`() = runTest {
        val viewModel: SettingsViewModel = loaded(PlayerScaffold.Spanish)

        assertEquals(stored(PlayerScaffold.Spanish), viewModel.state.value)
    }

    @Test
    fun `draws no help language as chosen until the phone holds one`() = runTest {
        val viewModel: SettingsViewModel = settings()

        assertEquals(settingsOf(stored = null), viewModel.state.value)
    }

    @Test
    fun `draws the help language the phone comes to hold while Settings is open`() = runTest {
        val viewModel: SettingsViewModel = settings()

        playerScaffold.value = PlayerScaffold.None

        assertEquals(stored(PlayerScaffold.None), viewModel.state.value)
    }

    @Test
    fun `sends a pick made before the phone holds a help language`() = runTest {
        val viewModel: SettingsViewModel = settings()

        viewModel.onIntent(SettingsIntent.ScaffoldPicked(PlayerScaffold.None))

        assertEquals(listOf(PlayerScaffold.None), sessions.scaffoldChanges)
    }

    @Test
    fun `draws the pick as saving while the api answers`() = runTest {
        val viewModel: SettingsViewModel = loaded(PlayerScaffold.Spanish)

        viewModel.onIntent(SettingsIntent.ScaffoldPicked(PlayerScaffold.None))

        assertEquals(
            settingsOf(
                PlayerScaffold.Spanish,
                SettingsUiState.Change.Saving(PlayerScaffold.None),
                firstReminder,
            ),
            viewModel.state.value,
        )
    }

    @Test
    fun `sends the pick once`() = runTest {
        val viewModel: SettingsViewModel = loaded(PlayerScaffold.Spanish)

        viewModel.onIntent(SettingsIntent.ScaffoldPicked(PlayerScaffold.None))
        viewModel.onIntent(SettingsIntent.ScaffoldPicked(PlayerScaffold.Spanish))
        viewModel.onIntent(SettingsIntent.ScaffoldPicked(PlayerScaffold.None))

        assertEquals(listOf(PlayerScaffold.None), sessions.scaffoldChanges)
    }

    @Test
    fun `sends nothing for the scaffold already stored`() = runTest {
        val viewModel: SettingsViewModel = loaded(PlayerScaffold.Spanish)

        viewModel.onIntent(SettingsIntent.ScaffoldPicked(PlayerScaffold.Spanish))

        assertEquals(emptyList<PlayerScaffold>(), sessions.scaffoldChanges)
    }

    @Test
    fun `draws the scaffold the app holds once the change answers`() = runTest {
        val viewModel: SettingsViewModel = loaded(PlayerScaffold.Spanish)
        viewModel.onIntent(SettingsIntent.ScaffoldPicked(PlayerScaffold.None))
        playerScaffold.value = PlayerScaffold.None

        sessions.answerScaffoldChange(ScaffoldChangeResult.Changed(playerWith(PlayerScaffold.None)))

        assertEquals(
            settingsOf(PlayerScaffold.None, SettingsUiState.Change.Saved, firstReminder),
            viewModel.state.value,
        )
    }

    @Test
    fun `returns to the stored value on a refusal`() = runTest {
        val viewModel: SettingsViewModel = loaded(PlayerScaffold.Spanish)
        viewModel.onIntent(SettingsIntent.ScaffoldPicked(PlayerScaffold.None))

        sessions.answerScaffoldChange(ScaffoldChangeResult.Refused)

        assertEquals(
            settingsOf(PlayerScaffold.Spanish, SettingsUiState.Change.Refused, firstReminder),
            viewModel.state.value,
        )
    }

    @Test
    fun `returns to the stored value when the api cannot be reached`() = runTest {
        val viewModel: SettingsViewModel = loaded(PlayerScaffold.Spanish)
        viewModel.onIntent(SettingsIntent.ScaffoldPicked(PlayerScaffold.None))

        sessions.answerScaffoldChange(ScaffoldChangeResult.Unreachable)

        assertEquals(
            settingsOf(PlayerScaffold.Spanish, SettingsUiState.Change.Unreachable, firstReminder),
            viewModel.state.value,
        )
    }

    @Test
    fun `returns to the stored value when the api answers a scaffold the client does not know`() = runTest {
        val viewModel: SettingsViewModel = loaded(PlayerScaffold.Spanish)
        viewModel.onIntent(SettingsIntent.ScaffoldPicked(PlayerScaffold.None))

        sessions.answerScaffoldChange(ScaffoldChangeResult.Changed(playerWith(scaffold = null)))

        assertEquals(
            settingsOf(PlayerScaffold.Spanish, SettingsUiState.Change.Unreachable, firstReminder),
            viewModel.state.value,
        )
    }

    @Test
    fun `sends a new pick once the last one is answered`() = runTest {
        val viewModel: SettingsViewModel = loaded(PlayerScaffold.Spanish)
        viewModel.onIntent(SettingsIntent.ScaffoldPicked(PlayerScaffold.None))
        sessions.answerScaffoldChange(ScaffoldChangeResult.Unreachable)

        viewModel.onIntent(SettingsIntent.ScaffoldPicked(PlayerScaffold.None))

        assertEquals(listOf(PlayerScaffold.None, PlayerScaffold.None), sessions.scaffoldChanges)
    }

    @Test
    fun `draws a held change that lands while Settings is open`() = runTest {
        val viewModel: SettingsViewModel = loaded(PlayerScaffold.None)

        playerScaffold.value = PlayerScaffold.Spanish

        assertEquals(stored(PlayerScaffold.Spanish), viewModel.state.value)
    }

    @Test
    fun `sends the scaffold Settings opened with once a held change answers with the other`() = runTest {
        val viewModel: SettingsViewModel = loaded(PlayerScaffold.None)
        playerScaffold.value = PlayerScaffold.Spanish

        viewModel.onIntent(SettingsIntent.ScaffoldPicked(PlayerScaffold.None))

        assertEquals(listOf(PlayerScaffold.None), sessions.scaffoldChanges)
    }

    @Test
    fun `draws the scaffold the app holds when the change answers an older one`() = runTest {
        val viewModel: SettingsViewModel = loaded(PlayerScaffold.None)
        viewModel.onIntent(SettingsIntent.ScaffoldPicked(PlayerScaffold.Spanish))
        playerScaffold.value = PlayerScaffold.Spanish
        playerScaffold.value = PlayerScaffold.None

        sessions.answerScaffoldChange(ScaffoldChangeResult.Changed(playerWith(PlayerScaffold.Spanish)))

        assertEquals(
            settingsOf(PlayerScaffold.None, SettingsUiState.Change.Saved, firstReminder),
            viewModel.state.value,
        )
    }

    @Test
    fun `sends the other scaffold after the change answers an older one than the app holds`() = runTest {
        val viewModel: SettingsViewModel = loaded(PlayerScaffold.None)
        viewModel.onIntent(SettingsIntent.ScaffoldPicked(PlayerScaffold.Spanish))
        playerScaffold.value = PlayerScaffold.Spanish
        playerScaffold.value = PlayerScaffold.None
        sessions.answerScaffoldChange(ScaffoldChangeResult.Changed(playerWith(PlayerScaffold.Spanish)))

        viewModel.onIntent(SettingsIntent.ScaffoldPicked(PlayerScaffold.Spanish))

        assertEquals(listOf(PlayerScaffold.Spanish, PlayerScaffold.Spanish), sessions.scaffoldChanges)
    }

    @Test
    fun `draws the scaffold the app holds when the change it already committed cannot be answered`() = runTest {
        val viewModel: SettingsViewModel = loaded(PlayerScaffold.Spanish)
        viewModel.onIntent(SettingsIntent.ScaffoldPicked(PlayerScaffold.None))
        playerScaffold.value = PlayerScaffold.None

        sessions.answerScaffoldChange(ScaffoldChangeResult.Unreachable)

        assertEquals(
            settingsOf(PlayerScaffold.None, SettingsUiState.Change.Unreachable, firstReminder),
            viewModel.state.value,
        )
    }

    @Test
    fun `sends the other scaffold after a change the app already holds cannot be answered`() = runTest {
        val viewModel: SettingsViewModel = loaded(PlayerScaffold.Spanish)
        viewModel.onIntent(SettingsIntent.ScaffoldPicked(PlayerScaffold.None))
        playerScaffold.value = PlayerScaffold.None
        sessions.answerScaffoldChange(ScaffoldChangeResult.Unreachable)

        viewModel.onIntent(SettingsIntent.ScaffoldPicked(PlayerScaffold.Spanish))

        assertEquals(listOf(PlayerScaffold.None, PlayerScaffold.Spanish), sessions.scaffoldChanges)
    }

    @Test
    fun `Me follows the reviews due of the learner it holds`() = runTest {
        learners.hold(nothingDue)
        val viewModel: SettingsViewModel = loaded(PlayerScaffold.Spanish)
        runCurrent()

        learners.hold(twoReviewsDue)
        runCurrent()

        assertEquals(false, isOffered(viewModel))
    }

    private fun settings(): SettingsViewModel =
        SettingsViewModel(
            sessions,
            FakePlayerLanguageReader(scaffold = playerScaffold),
            reminders,
            notifications,
            learners,
        )

    private fun loaded(scaffold: PlayerScaffold): SettingsViewModel {
        playerScaffold.value = scaffold
        return settings()
    }

    private fun stored(scaffold: PlayerScaffold): SettingsUiState =
        settingsOf(scaffold)

    private fun isOffered(viewModel: SettingsViewModel): Boolean =
        viewModel.state.value.reminder.isOffered

    private fun playerWith(scaffold: PlayerScaffold?): SignedInPlayer =
        SignedInPlayer(email = "ines@sotoverde.es", isEmailVerified = true, scaffold = scaffold)
}
