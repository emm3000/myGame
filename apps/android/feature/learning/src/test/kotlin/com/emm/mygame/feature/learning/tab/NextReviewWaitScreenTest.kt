package com.emm.mygame.feature.learning.tab

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
class NextReviewWaitScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val inSpanish: CopyLanguage = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Scaffold)

    private val inEnglish: CopyLanguage = CopyLanguage(ScaffoldLanguage.None, ChromePhase.English)

    private val nowhere: ReviewTabNavigation = ReviewTabNavigation(
        onReviewsOpen = {},
        onTalkOpen = {},
        onPracticeOpen = {},
        onLessonOpen = {},
        onTextOpen = {},
        onHomeOpen = {},
    )

    private val dueAt: Instant = Instant.fromEpochMilliseconds(
        LocalDateTime.of(2026, 12, 22, 15, 30).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
    )

    @Test
    fun `a wait of several days is written in days before the local clock`() {
        show(wait = 5.days, language = inSpanish)

        composeRule.onNodeWithText("Siguiente repaso: 5\u00a0días · 22 dic 15:30").assertIsDisplayed()
    }

    @Test
    fun `a wait of one day is written in the singular`() {
        show(wait = 1.days, language = inSpanish)

        composeRule.onNodeWithText("Siguiente repaso: 1\u00a0día · mañana 15:30").assertIsDisplayed()
    }

    @Test
    fun `a learner with no help language reads several days in English`() {
        show(wait = 5.days, language = inEnglish)

        composeRule.onNodeWithText("Next review: 5\u00a0days · Dec 22 3:30\u202fPM").assertIsDisplayed()
    }

    @Test
    fun `a learner with no help language reads one day in the singular`() {
        show(wait = 1.days, language = inEnglish)

        composeRule.onNodeWithText("Next review: 1\u00a0day · tomorrow 3:30\u202fPM").assertIsDisplayed()
    }

    @Test
    fun `a wait under 24 hours keeps hours and minutes before the local clock`() {
        show(wait = 23.hours + 59.minutes, language = inSpanish)

        composeRule.onNodeWithText("Siguiente repaso: 23\u00a0h 59\u00a0min · mañana 15:30").assertIsDisplayed()
    }

    private fun show(wait: Duration, language: CopyLanguage) {
        val noneDue: ReviewTabUiState.Reviews = ReviewTabUiState.Reviews.NoneDue(
            nextReview = ReviewTabUiState.NextReview(remaining = wait, at = dueAt),
        )
        composeRule.setContent {
            MyGameTheme {
                ProvideCopyLanguage(language = language) {
                    ReviewTabScreen(
                        state = ReviewTabUiState.Content(reviews = noneDue, toWorkOn = null, texts = emptyList()),
                        onIntent = {},
                        navigation = nowhere,
                    )
                }
            }
        }
    }
}
