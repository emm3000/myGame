package com.emm.mygame.feature.account.settings

import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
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

class SettingsReminderOfferViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val sessions: FakeSessionRepository = FakeSessionRepository()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val allowedNotifications: FakeReminderNotifications =
        FakeReminderNotifications(areAllowed = true, canAsk = true)

    private val offReminder: FakeStudyReminderSettings = FakeStudyReminderSettings(StudyReminderChoice.firstChoice)

    private val onReminder: FakeStudyReminderSettings =
        FakeStudyReminderSettings(StudyReminderChoice.firstChoice.copy(isOn = true))

    private fun shownWith(reminders: FakeStudyReminderSettings, held: LearnerSnapshot?): SettingsViewModel {
        held?.let(learner::hold)
        return SettingsViewModel(
            sessions,
            FakePlayerLanguageReader(scaffold = MutableStateFlow(PlayerScaffold.Spanish)),
            reminders,
            allowedNotifications,
            learner,
        )
    }

    private fun isOffered(viewModel: SettingsViewModel): Boolean =
        viewModel.state.value.reminder.isOffered

    @Test
    fun `offers the reminder with nothing due and the reminder off`() = runTest {
        val viewModel: SettingsViewModel = shownWith(offReminder, nothingDue)
        runCurrent()

        assertEquals(true, isOffered(viewModel))
    }

    @Test
    fun `offers the reminder with nothing due and a lesson to study`() = runTest {
        val lessonToStudy: LearnerNextStep = LearnerNextStep.LessonToStudy(LessonId("lesson-2"))

        val viewModel: SettingsViewModel = shownWith(offReminder, learnerOn(lessonToStudy))
        runCurrent()

        assertEquals(true, isOffered(viewModel))
    }

    @Test
    fun `offers no reminder while reviews are due`() = runTest {
        val viewModel: SettingsViewModel = shownWith(offReminder, twoReviewsDue)
        runCurrent()

        assertEquals(false, isOffered(viewModel))
    }

    @Test
    fun `offers no reminder once it is on`() = runTest {
        val viewModel: SettingsViewModel = shownWith(onReminder, nothingDue)
        runCurrent()

        assertEquals(false, isOffered(viewModel))
    }

    @Test
    fun `offers no reminder while no learner is held`() = runTest {
        val viewModel: SettingsViewModel = shownWith(offReminder, null)
        runCurrent()

        assertEquals(false, isOffered(viewModel))
    }

    @Test
    fun `takes the offer away once the reminder is turned on`() = runTest {
        val viewModel: SettingsViewModel = shownWith(offReminder, nothingDue)
        runCurrent()

        viewModel.onIntent(SettingsIntent.ReminderSwitched(isOn = true))
        runCurrent()

        assertEquals(false, isOffered(viewModel))
    }

    @Test
    fun `a reminder turned off after a review fell due with Settings open draws no offer`() = runTest {
        val viewModel: SettingsViewModel = shownWith(onReminder, nothingDue)
        runCurrent()
        learner.hold(twoReviewsDue)

        viewModel.onIntent(SettingsIntent.ReminderSwitched(isOn = false))
        runCurrent()

        assertEquals(false, isOffered(viewModel))
    }

    @Test
    fun `an offer drawn at the opening stays away once the reminder is turned on and off with reviews due`() = runTest {
        val viewModel: SettingsViewModel = shownWith(offReminder, nothingDue)
        runCurrent()
        learner.hold(twoReviewsDue)

        viewModel.onIntent(SettingsIntent.ReminderSwitched(isOn = true))
        viewModel.onIntent(SettingsIntent.ReminderSwitched(isOn = false))
        runCurrent()

        assertEquals(false, isOffered(viewModel))
    }

    @Test
    fun `a reminder turned off with nothing due draws the offer`() = runTest {
        val viewModel: SettingsViewModel = shownWith(onReminder, nothingDue)
        runCurrent()

        viewModel.onIntent(SettingsIntent.ReminderSwitched(isOn = false))
        runCurrent()

        assertEquals(true, isOffered(viewModel))
    }
}
