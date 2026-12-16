package com.emm.mygame

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.designsystem.navigation.NAVIGATION_BAR
import com.emm.mygame.core.testing.FakeStudyAnswerSink
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ShellTownReadTest : ServedAppFixture() {

    override val answers: Map<String, String> = mapOf(
        "/learner" to LESSON_READY,
        "/reviews" to SCHOOL_DUE,
        ANSWER_PATH to SCHOOL_ANSWERED,
    )

    private val tabs: SemanticsMatcher = hasClickAction() and hasAnyAncestor(hasTestTag(NAVIGATION_BAR))

    @Test
    fun `opening and refreshing the shell sends no town read`() {
        showing(repositoriesOver(FakeStudyAnswerSink()), Destination.Today, Destination.Review)
        waitForLine("escuela")
        composeRule.onNodeWithText("escuela").performScrollTo().performClick()
        composeRule.onNode(hasTestTag(INK_PILL) and hasText("Comprobar")).performScrollTo().performClick()
        composeRule.waitUntil(WAIT_MILLIS) { ANSWER_PATH in askedPaths }
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitUntil(WAIT_MILLIS) { tabCount() > 0 }

        val readsBeforeTheWalk: Int = learnerReads()
        repeat(tabCount()) { tab: Int ->
            composeRule.onAllNodes(tabs)[tab].performClick()
            composeRule.waitForIdle()
        }
        composeRule.onAllNodes(tabs)[0].performClick()
        composeRule.waitUntil(WAIT_MILLIS) { learnerReads() > readsBeforeTheWalk + 1 }

        assertEquals(emptyList<String>(), askedPaths.filter { path: String -> path.startsWith("/town") })
    }

    private fun tabCount(): Int = composeRule.onAllNodes(tabs).fetchSemanticsNodes().size

    private fun learnerReads(): Int = askedPaths.count { path: String -> path == "/learner" }

    private fun waitForLine(line: String) {
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithText(line).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private companion object {
        const val ANSWER_PATH: String = "/reviews/lesson-1-2/answer"
        const val SCHOOL_DUE: String =
            """{"due":[{"mode":"recognition","wordId":"lesson-1-2","lessonId":"lesson-1",""" +
                """"dueAt":"2026-11-17T09:00:00.000Z","word":"school",""" +
                """"frame":[{"text":"The kids walk to school.","support":null}],""" +
                """"choices":[{"choiceId":"0a1b2c3d","gloss":"escuela"},""" +
                """{"choiceId":"4e5f6a7b","gloss":"comida"}]}],""" +
                """"readFirst":[],"nextDueAt":null,"readAt":"2026-11-17T10:00:00.000Z"}"""
        const val SCHOOL_ANSWERED: String =
            """{"verdict":{"kind":"correct","word":"school","gloss":"escuela",""" +
                """"dueAt":"2026-11-19T09:10:00.000Z","stableWordCount":0,"retainedWordCount":0,""" +
                """"retainedLesson":null}}"""
    }
}
