package com.emm.mygame.feature.shell.bar

import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import com.emm.mygame.feature.shell.learnerOf
import kotlin.time.Instant
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppNavigationBarTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `the Learn tab speaks what its count counts in English`() {
        showBar(CopyLanguage(ScaffoldLanguage.None, ChromePhase.English))

        composeRule.onNodeWithContentDescription("Learn, Reviews due: 5").assertExists()
    }

    @Test
    fun `the Learn tab speaks what its count counts in Spanish`() {
        showBar(CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Scaffold))

        composeRule.onNodeWithContentDescription("Aprender, Repasos pendientes: 5").assertExists()
    }

    private fun showBar(language: CopyLanguage) {
        composeRule.setContent {
            ProvideCopyLanguage(language = language) {
                MyGameTheme {
                    AppNavigationBar(
                        open = Tab.Today,
                        learner = learnerOf(readAt, nextStep = fiveReviewsDue),
                        onTabOpen = {},
                    )
                }
            }
        }
    }
}

private val fiveReviewsDue: LearnerNextStep = LearnerNextStep.Reviews(count = 5, readFirst = emptyList())

private val readAt: Instant = Instant.parse("2026-11-07T10:00:00Z")
