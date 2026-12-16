package com.emm.mygame

import android.app.AlarmManager
import android.content.Context
import android.content.SharedPreferences
import com.emm.mygame.core.network.platform.ApiRepositories
import com.emm.mygame.reminder.StudyReminderAlarm
import com.emm.mygame.reminder.StudyReminderSink
import com.emm.mygame.reminder.StudyReminderStore
import java.time.LocalTime
import java.time.ZoneOffset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class StudyReminderLearnerReadTest : ServedAppFixture() {

    override val answers: Map<String, String> = mapOf("/learner" to LESSON_READY)

    private val scheduled: List<SeenAlarm>
        get() = shadowOf(application.getSystemService(AlarmManager::class.java)).scheduledAlarms.map(::seenAlarmOf)

    @Test
    fun `the reminder is set from the learner read with no report read`() {
        showOverAnOlderBuildsReminder(Destination.Today)

        waitForTheReminderOfTheLearnerRead()

        assertEquals(emptyList<String>(), askedPaths.filter { path: String -> path.startsWith("/report") })
    }

    @Test
    fun `opening Me sets the reminder from the learner read`() {
        showOverAnOlderBuildsReminder(Destination.Today, Destination.Settings)

        waitForTheReminderOfTheLearnerRead()
    }

    private fun waitForTheReminderOfTheLearnerRead() {
        composeRule.waitUntil(WAIT_MILLIS) { scheduled == listOf(wakeUpAt("2026-11-17T19:00:00Z")) }
    }

    private fun showOverAnOlderBuildsReminder(vararg destinations: Destination) {
        val alarm = StudyReminderAlarm(application, morning, zone = { ZoneOffset.UTC })
        lateinit var repositories: ApiRepositories
        val sink = StudyReminderSink(
            store = lazyOf(StudyReminderStore(olderBuildsPreferences(), onChange = alarm::schedule)),
            learner = { repositories.learner },
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
        )
        repositories = repositoriesOver(sink)
        showing(repositories, *destinations)
    }

    private fun olderBuildsPreferences(): SharedPreferences =
        application.getSharedPreferences("study-reminder-older-build-test", Context.MODE_PRIVATE).also {
            it.edit()
                .putBoolean("is_on", true)
                .putInt("time_second_of_day", LocalTime.of(19, 0).toSecondOfDay())
                .putString("cards_waiting_from", "2026-11-20T09:00:00Z")
                .commit()
        }
}
