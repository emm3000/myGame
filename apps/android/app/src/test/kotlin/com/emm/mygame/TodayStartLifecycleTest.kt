package com.emm.mygame

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.account.RestoreResult
import com.emm.mygame.core.model.account.SignedInPlayer
import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.ReviewsReadResult
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.LessonStartResult
import com.emm.mygame.core.testing.reviewsStepOf
import kotlin.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = ReminderTapApplication::class)
class TodayStartLifecycleTest {

    @get:Rule
    val composeRule: ComposeTestRule = createEmptyComposeRule()

    private val application: ReminderTapApplication = RuntimeEnvironment.getApplication() as ReminderTapApplication

    private val readAt: Instant = Instant.parse("2026-11-05T10:00:00Z")

    private val firstLesson: LessonId = LessonId("lesson-1")

    private val learnTitle: SemanticsMatcher = hasText(LEARN_TAB) and isHeading()

    @Before
    fun restoreASessionWithALessonToStudy() {
        val player: SignedInPlayer =
            SignedInPlayer("ines@example.com", isEmailVerified = true, scaffold = PlayerScaffold.Spanish)
        repeat(READS) { application.sessions.answerRestore(RestoreResult.SignedIn(player)) }
        val nothingToReview: DueReviews =
            DueReviews(due = emptyList(), readFirst = emptyList(), nextDueAt = null, readAt = readAt)
        repeat(READS) { application.learning.answerRead(ReviewsReadResult.Read(nothingToReview)) }
        application.learner.answerRead(
            LearnerReadResult.Read(learnerAt(LearnerNextStep.LessonToStudy(firstLesson, text = null))),
        )
    }

    @Test
    fun `a start answered after the activity recreates opens the lesson's words`() {
        val activity: ActivityController<MainActivity> = startingTheLesson()

        composeRule.runOnIdle { activity.recreate() }
        composeRule.waitForIdle()
        answerTheStart()

        waitForLine(FIRST_WORD_FRAME)
    }

    @Test
    fun `a start answered in the background shows the lesson's words on the return`() {
        val activity: ActivityController<MainActivity> = startingTheLesson()

        composeRule.runOnIdle { activity.pause().stop() }
        answerTheStart()
        composeRule.runOnIdle { activity.restart().resume() }

        waitForLine(FIRST_WORD_FRAME)
    }

    @Test
    fun `the words a start opened are not opened again when the activity recreates after back`() {
        val activity: ActivityController<MainActivity> = startingTheLesson()
        answerTheStart()
        waitForLine(FIRST_WORD_FRAME)
        composeRule.runOnIdle { activity.get().onBackPressedDispatcher.onBackPressed() }
        waitForLine(READ_THE_WORDS)

        composeRule.runOnIdle { activity.recreate() }

        waitForLine(READ_THE_WORDS)
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodes(hasText(FIRST_WORD_FRAME)).fetchSemanticsNodes().size)
    }

    @Test
    fun `a tab change drops the opening, even when the activity recreates before Today is gone`() {
        val activity: ActivityController<MainActivity> = startingTheLesson()
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithContentDescription(LEARN_TAB).performClick()
        repeat(2) { composeRule.mainClock.advanceTimeByFrame() }

        composeRule.runOnUiThread { activity.recreate() }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitUntil(WAIT_MILLIS) { composeRule.onAllNodes(learnTitle).fetchSemanticsNodes().isNotEmpty() }
        answerTheStart()
        composeRule.onNodeWithContentDescription(TODAY_TAB).performClick()

        waitForLine(READ_THE_WORDS)
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodes(hasText(FIRST_WORD_FRAME)).fetchSemanticsNodes().size)
    }

    private fun startingTheLesson(): ActivityController<MainActivity> {
        val activity: ActivityController<MainActivity> = Robolectric.buildActivity(MainActivity::class.java).setup()
        waitForLine(STUDY_LESSON_ONE)
        composeRule.onNode(hasText(STUDY_LESSON_ONE) and hasClickAction()).performScrollTo().performClick()
        composeRule.waitForIdle()
        return activity
    }

    private fun answerTheStart() {
        application.learner.answerStart(LessonStartResult.Started(wordsToRead()))
        repeat(READS) { application.learner.answerRead(LearnerReadResult.Read(wordsToRead())) }
    }

    private fun wordsToRead(): LearnerSnapshot =
        learnerAt(reviewsStepOf(count = 5, readFirst = listOf(firstLesson)))

    private fun learnerAt(nextStep: LearnerNextStep): LearnerSnapshot = learnerOf(
        readAt,
        lessons = listOf(learnerLessonOf(firstLesson, listOf(learnerWordOf("water", "agua", FIRST_WORD_FRAME)))),
        nextStep = nextStep,
    )

    private fun waitForLine(line: String) {
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodes(hasText(line)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private companion object {
        const val WAIT_MILLIS: Long = 5_000
        const val READS: Int = 6
        const val STUDY_LESSON_ONE: String = "Estudiar la lección 1"
        const val READ_THE_WORDS: String = "Leer las palabras"
        const val TODAY_TAB: String = "Hoy"
        const val LEARN_TAB: String = "Aprender"
        const val FIRST_WORD_FRAME: String = "I drink water."
    }
}
