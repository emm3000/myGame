package com.emm.mygame.navigation

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.emm.mygame.core.designsystem.navigation.NAVIGATION_BAR
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LessonStartResult
import com.emm.mygame.core.model.town.TownReadResult
import com.emm.mygame.core.model.town.TownResourceKind
import com.emm.mygame.core.model.town.TownSite
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.model.town.hiring.TownHireKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

@RunWith(RobolectricTestRunner::class)
class TodayNavigationTest : AppNavigationFixture() {

    @Test
    fun `a player with no town stays on Today, its first card the learner's next step`() {
        signedInReading(
            TownReadResult.NoTown,
            learnerRead = playedLearner(nextStep = LearnerNextStep.LessonToStudy(firstLesson, text = null)),
        )

        wayOn(STUDY_LESSON_ONE).assertIsDisplayed()
        composeRule.onAllNodes(hasText(NAMING_TITLE)).assertCountEquals(0)
    }

    @Test
    fun `Read the words on the first card opens the unread lesson's words`() {
        signedInReading(TownReadResult.Read(playedTown()), learnerRead = wordsToRead)
        repeat(2) { learning.answerRead(noReviews) }

        wayOn(READ_THE_WORDS).performClick()

        waitForLine("I drink water.")
    }

    @Test
    fun `a start on Today opens that lesson's words`() {
        onTodayWithALessonToStudy()
        wayOn(STUDY_LESSON_ONE).performClick()

        learner.answerStart(LessonStartResult.Started(wordsToRead))

        waitForLine(FIRST_LESSON_FRAME)
    }

    @Test
    fun `back from a started lesson's words shows Today alone, its first card the reviews through those words`() {
        onTodayWithALessonToStudy()
        wayOn(STUDY_LESSON_ONE).performClick()
        learner.answerStart(LessonStartResult.Started(wordsToRead))
        waitForLine(FIRST_LESSON_FRAME)

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        waitForLine(REVIEWS_DUE)
        wayOn(READ_THE_WORDS).assertIsDisplayed()
        composeRule.onAllNodes(hasText(FIRST_LESSON_FRAME)).assertCountEquals(0)
        assertFalse(composeRule.activity.onBackPressedDispatcher.hasEnabledCallbacks())
    }

    @Test
    fun `a start answered after the learner left Today opens nothing, then or on their return`() {
        onTodayWithALessonToStudy()
        wayOn(STUDY_LESSON_ONE).performClick()
        tab("Aprender").performClick()
        waitForLine(LEARN_LESSON_ONE)

        learner.answerStart(LessonStartResult.Started(wordsToRead))
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasText(FIRST_LESSON_FRAME)).assertCountEquals(0)
        tab("Hoy").performClick()

        waitForLine(REVIEWS_DUE)
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasText(FIRST_LESSON_FRAME)).assertCountEquals(0)
        wayOn(READ_THE_WORDS).assertIsDisplayed()
    }

    @Test
    fun `a start answered while Today gives way to another tab opens nothing`() {
        onTodayWithALessonToStudy()
        wayOn(STUDY_LESSON_ONE).performClick()
        val learnTab: SemanticsNodeInteraction = tab("Aprender")
        composeRule.mainClock.autoAdvance = false
        learnTab.performClick()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeByFrame()

        learner.answerStart(LessonStartResult.Started(wordsToRead))
        composeRule.mainClock.autoAdvance = true

        waitForLine(LEARN_LESSON_ONE)
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasText(FIRST_LESSON_FRAME)).assertCountEquals(0)
    }

    @Test
    fun `a start the learner left Today during opens nothing after a return too quick to see the other tab`() {
        onTodayWithALessonToStudy()
        wayOn(STUDY_LESSON_ONE).performClick()
        val learnTab: SemanticsNodeInteraction = tab("Aprender")
        val todayTab: SemanticsNodeInteraction = tab("Hoy")
        composeRule.mainClock.autoAdvance = false
        learnTab.performClick()
        repeat(2) { composeRule.mainClock.advanceTimeByFrame() }
        todayTab.performClick()
        repeat(2) { composeRule.mainClock.advanceTimeByFrame() }
        composeRule.mainClock.autoAdvance = true

        learner.answerStart(LessonStartResult.Started(wordsToRead))

        waitForLine(REVIEWS_DUE)
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasText(FIRST_LESSON_FRAME)).assertCountEquals(0)
    }

    @Test
    fun `two taps on Study start one lesson and open its words once`() {
        onTodayWithALessonToStudy()
        wayOn(STUDY_LESSON_ONE).performTouchInput { doubleClick() }
        learner.answerStart(LessonStartResult.Started(wordsToRead))
        waitForLine(FIRST_LESSON_FRAME)

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        waitForLine(REVIEWS_DUE)
        assertEquals(listOf(firstLesson), learner.lessonStarts)
        assertFalse(composeRule.activity.onBackPressedDispatcher.hasEnabledCallbacks())
    }

    @Test
    fun `the job's row in In progress opens the region map, and back returns to Today`() {
        signedInReading(TownReadResult.Read(playedTown().copy(job = jobOnTheWay())))

        link(JOB_ON_THE_WAY).performClick()
        waitForLine(MAP_TITLE)
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        waitForLine(JOB_ON_THE_WAY)
        composeRule.onAllNodes(hasText(MAP_TITLE)).assertCountEquals(0)
    }

    @Test
    fun `a task screen draws no bar`() {
        signedInReading(TownReadResult.Read(playedTown()), learnerRead = wordsToRead)
        repeat(2) { learning.answerRead(noReviews) }
        wayOn(READ_THE_WORDS).performClick()
        waitForLine("I drink water.")

        composeRule.onAllNodes(hasTestTag(NAVIGATION_BAR)).assertCountEquals(0)
    }

    @Test
    fun `Learn carries the count the reviews hold`() {
        signedInReading(
            TownReadResult.Read(playedTown()),
            learnerRead = playedLearner(nextStep = LearnerNextStep.Reviews(count = 3, readFirst = emptyList())),
        )

        waitedFor(
            hasContentDescription("Aprender, Repasos pendientes: 3").and(hasAnyAncestor(hasTestTag(NAVIGATION_BAR))),
        )
    }

    private fun onTodayWithALessonToStudy() {
        signedInReading(
            TownReadResult.NoTown,
            learnerRead = playedLearner(nextStep = LearnerNextStep.LessonToStudy(firstLesson, text = null)),
            learnerReads = READS_ON_ARRIVAL,
        )
        wayOn(STUDY_LESSON_ONE).assertIsDisplayed()
        answeringTheLearner(wordsToRead)
        repeat(2) { learning.answerRead(noReviews) }
    }

    private fun jobOnTheWay(): TownSnapshot.Job = TownSnapshot.Job(
        site = TownSite(region = 1, area = 1, site = 3),
        team = mapOf(TownHireKind.Worker to 3, TownHireKind.Truck to 1),
        task = TownSnapshot.JobTask.Hours(hours = 2),
        pay = TownResourceKind.entries.associateWith { 0L },
        phase = TownSnapshot.JobPhase.Outbound,
        sentAt = readAt,
        arrivesAt = readAt + 10.minutes,
        leavesAt = readAt + 2.hours,
        returnsAt = readAt + 3.hours,
        calledBackAt = null,
    )

    private companion object {
        const val FIRST_LESSON_FRAME: String = "I drink water."
        const val REVIEWS_DUE: String = "Repasos pendientes: 5"
        const val LEARN_LESSON_ONE: String = "Lección 1"
        const val JOB_ON_THE_WAY: String = "Tu equipo va en camino, llega en"
        const val MAP_TITLE: String = "Mapa"
        const val STUDY_LESSON_ONE: String = "Estudiar la lección 1"
        const val READ_THE_WORDS: String = "Leer las palabras"
    }
}
