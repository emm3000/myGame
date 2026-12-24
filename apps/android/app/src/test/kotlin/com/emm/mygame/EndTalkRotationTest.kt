package com.emm.mygame

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeLearningRepository
import kotlin.time.Clock
import kotlin.time.Instant
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.android.controller.ActivityController

@RunWith(RobolectricTestRunner::class)
class EndTalkRotationTest {

    @get:Rule
    val composeRule: ComposeTestRule = createEmptyComposeRule()

    private val learning: FakeLearningRepository = FakeLearningRepository()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val talkLink: SemanticsMatcher = hasText("Habla de tu trabajo") and hasClickAction()

    private val talkOpening: SemanticsMatcher = hasText("Yesterday I worked on…")

    @Before
    fun reviewOneWord() {
        val readAt: Instant = Clock.System.now()
        val lesson = LessonId("lesson-1")
        learning.answerSchoolHad(lesson, readAt)
        repeat(LEARNER_READS) {
            learner.answerRead(LearnerReadResult.Read(learnerOf(readAt, lessons = listOf(learnerLessonOf(lesson)))))
        }
        RebuildHostActivity.shown = RebuildHostActivity.Shown(
            app = FakeAppGraph(fakePortBindings(learning = learning, learner = learner)),
            destinations = listOf(Destination.Home, Destination.Review),
        )
    }

    @After
    fun forgetTheHostContent() {
        RebuildHostActivity.shown = null
    }

    private fun waitFor(matcher: SemanticsMatcher) {
        composeRule.waitUntil(WAIT_MILLIS) { composeRule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun tap(matcher: SemanticsMatcher) {
        waitFor(matcher)
        composeRule.onNode(matcher).performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `system back after a rotation returns to the end of the reviews the talk was opened from`() {
        val host: ActivityController<RebuildHostActivity> =
            Robolectric.buildActivity(RebuildHostActivity::class.java).setup()
        tap(hasText("escuela"))
        tap(hasTestTag(INK_PILL) and hasText("Comprobar"))
        tap(hasTestTag(INK_PILL) and hasText("Siguiente"))
        tap(talkLink)
        waitFor(talkOpening)
        RuntimeEnvironment.setQualifiers("+land")
        composeRule.runOnIdle { host.recreate() }
        waitFor(talkOpening)

        composeRule.runOnIdle { host.get().onBackPressedDispatcher.onBackPressed() }

        waitFor(hasText("Ir a Inicio"))
        composeRule.onNode(talkLink).assertExists()
        composeRule.onNode(talkOpening).assertDoesNotExist()
    }

    private companion object {
        const val WAIT_MILLIS: Long = 5_000
        const val LEARNER_READS: Int = 5
    }
}
