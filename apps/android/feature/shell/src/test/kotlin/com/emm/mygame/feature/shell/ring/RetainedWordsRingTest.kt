package com.emm.mygame.feature.shell.ring

import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.feature.shell.learnerOf
import com.emm.mygame.feature.shell.shellBindings
import kotlin.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.core.KoinApplication
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RetainedWordsRingTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val graph: KoinApplication = koinApplication {
        allowOverride(false)
        modules(
            shellBindings,
            module {
                single<LearnerRepository> { learner }
            },
        )
    }

    @Test
    fun `reads the learner when its screen does not`() {
        learner.answerRead(LearnerReadResult.Read(learnerOf(readAt)))

        showRing(doesScreenReadLearner = false)
        composeRule.waitUntil { learner.readCount == 1 }

        assertEquals(1, learner.readCount)
    }

    @Test
    fun `leaves the read to a screen that reads the learner`() {
        showRing(doesScreenReadLearner = true)
        composeRule.waitForIdle()

        assertEquals(0, learner.readCount)
    }

    private fun showRing(doesScreenReadLearner: Boolean) {
        composeRule.setContent {
            KoinIsolatedContext(context = graph) {
                MyGameTheme {
                    RetainedWordsRing(doesScreenReadLearner = doesScreenReadLearner)
                }
            }
        }
    }
}

private val readAt: Instant = Instant.parse("2026-11-07T10:00:00Z")
