package com.emm.mygame.navigation

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import com.emm.mygame.Destination
import com.emm.mygame.core.model.learning.TextId
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
class DoorRingNavigationTest : AppNavigationFixture() {

    @Test
    fun `a text's page draws no ring`() {
        showingStack(
            Destination.Today,
            Destination.Lessons,
            Destination.LessonsText(TextId("text-1")),
            learnerRead = playedLearner(retainedWords = threeOfFive),
        )
        runBlocking { learner.read() }
        link("Aprender")
        ShadowLooper.idleMainLooper(1, TimeUnit.SECONDS)
        composeRule.waitForIdle()

        composeRule.onAllNodes(hasText(THREE_OF_FIVE)).assertCountEquals(0)
    }
}
