package com.emm.mygame

import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.SharedPreferences
import com.emm.mygame.core.model.account.PlayerChromePhase
import com.emm.mygame.core.model.account.PlayerLanguage
import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.reminder.StudyReminderChoice
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.reminder.StudyReminderAlarm
import com.emm.mygame.reminder.StudyReminderSink
import com.emm.mygame.reminder.StudyReminderStore
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import java.time.LocalTime
import java.time.ZoneOffset
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
class StudyReminderLearnerTest {

    private val application: Application = RuntimeEnvironment.getApplication()

    private val morning: Instant = Instant.parse("2026-11-17T10:00:00Z")

    private val twoDaysLater: Instant = Instant.parse("2026-11-19T09:00:00Z")

    private val preferences: SharedPreferences =
        application.getSharedPreferences("study-reminder-learner-test", Context.MODE_PRIVATE)

    private val onAtSevenPm: StudyReminderChoice = StudyReminderChoice(isOn = true, time = LocalTime.of(19, 0))

    private val englishOnly: PlayerLanguage = PlayerLanguage(PlayerScaffold.None, PlayerChromePhase.English)

    private val scheduledInstants: List<SeenAlarm>
        get() = shadowOf(application.getSystemService(AlarmManager::class.java)).scheduledAlarms.map(::seenAlarmOf)

    private fun alarmAt(now: Instant): StudyReminderAlarm =
        StudyReminderAlarm(application, clockAt(now), zone = { ZoneOffset.UTC })

    private fun storeOver(alarm: StudyReminderAlarm): StudyReminderStore =
        StudyReminderStore(preferences, onChange = alarm::schedule)

    private fun TestScope.sinkOver(store: StudyReminderStore): StudyReminderSink =
        StudyReminderSink(store = lazyOf(store), learner = { FakeLearnerRepository() }, scope = backgroundScope)

    @Test
    fun `schedules at the learner's next due instant, never at a lesson's finish or a holdout check`() = runTest {
        preferences.edit()
            .putString("lesson_finishing_at", "2026-11-17T10:05:00Z")
            .putBoolean("is_check_due", true)
            .commit()
        val store: StudyReminderStore = storeOver(alarmAt(morning))
        store.choose(onAtSevenPm)

        sinkOver(store).learnerAnswered(
            learnerOf(morning, nextStep = LearnerNextStep.CaughtUp(text = null), nextDueAt = twoDaysLater),
            areCardsFresh = true,
        )

        assertEquals(listOf(wakeUpAt("2026-11-19T19:00:00Z")), scheduledInstants)
    }

    @Test
    fun `a learner with nothing due and a lesson to study gets the lesson-ready reminder`() = runTest {
        val store: StudyReminderStore = storeOver(alarmAt(morning))
        store.choose(onAtSevenPm)
        val lessonToStudy = LearnerNextStep.LessonToStudy(LessonId("lesson-2"), text = null)

        sinkOver(store).learnerAnswered(
            learnerOf(morning, nextStep = lessonToStudy, nextDueAt = twoDaysLater),
            areCardsFresh = true,
        )
        val scheduled: List<SeenAlarm> = scheduledInstants
        alarmAt(Instant.parse("2026-11-17T19:00:30Z")).fire(store.choice.value, store.facts.value, englishOnly)

        assertEquals(
            listOf(wakeUpAt("2026-11-17T19:00:00Z")) to listOf("A lesson is ready."),
            scheduled to postedTitles(),
        )
    }

    private fun postedTitles(): List<String> =
        shadowOf(application.getSystemService(NotificationManager::class.java)).allNotifications
            .map { posted: Notification -> posted.extras.getCharSequence(Notification.EXTRA_TITLE).toString() }
}
