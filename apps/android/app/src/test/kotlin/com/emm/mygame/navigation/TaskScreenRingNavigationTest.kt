package com.emm.mygame.navigation

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import com.emm.mygame.Destination
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

@RunWith(ParameterizedRobolectricTestRunner::class)
class TaskScreenRingNavigationTest(private val task: TaskScreen) : AppNavigationFixture() {

    @Test
    fun `a task screen's header draws no ring`() {
        learning.answerRead(noReviews)
        showingStack(
            Destination.Today,
            Destination.Lessons,
            task.shown,
            learnerRead = playedLearner(retainedWords = threeOfFive),
        )
        waitedFor(task.exit)
        ShadowLooper.idleMainLooper(1, TimeUnit.SECONDS)
        composeRule.waitForIdle()

        composeRule.onAllNodes(hasText(THREE_OF_FIVE)).assertCountEquals(0)
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun tasks(): List<TaskScreen> = TaskScreen.entries
    }
}
