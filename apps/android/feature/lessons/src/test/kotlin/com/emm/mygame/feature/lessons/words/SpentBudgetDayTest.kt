package com.emm.mygame.feature.lessons.words

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.SentenceFeedbackResult
import com.emm.mygame.core.model.learning.lessons.LessonReading
import com.emm.mygame.core.model.learning.lessons.LessonReadingResult
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeLessonReadingRepository
import com.emm.mygame.core.testing.FakeSentenceFeedbackRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.feature.lessons.learnerLessonOf
import com.emm.mygame.feature.lessons.learnerOf
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SpentBudgetDayTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val readings: FakeLessonReadingRepository = FakeLessonReadingRepository()

    private val feedback: FakeSentenceFeedbackRepository = FakeSentenceFeedbackRepository()

    private val opensAt: Instant = localInstantOf(LocalDateTime.of(2026, 12, 9, 18, 30))

    private val beforeMidnight: Instant = localInstantOf(LocalDateTime.of(2026, 12, 8, 22, 0))

    private val afterMidnight: Instant = localInstantOf(LocalDateTime.of(2026, 12, 9, 1, 0))

    private fun TestScope.drawSpentBudget(visit: LessonVisit, phoneNow: Instant) {
        val viewModel: LessonWordsViewModel =
            lessonWordsViewModelOf(learner, feedback = feedback, visit = visit, readings = readings, start = phoneNow)
        runCurrent()
        viewModel.onIntent(LessonWordsIntent.OutLoudTapped)
        viewModel.onIntent(LessonWordsIntent.SaidTapped)
        viewModel.onIntent(LessonWordsIntent.OwnSentenceOpened)
        viewModel.onIntent(LessonWordsIntent.OwnSentenceChanged("I go home after work."))
        viewModel.onIntent(LessonWordsIntent.CheckSentenceTapped)
        feedback.answer(SentenceFeedbackResult.BudgetSpent(opensAt))
        runCurrent()
        val shown: LessonWordsUiState = viewModel.state.value
        composeRule.setContent {
            MyGameTheme {
                LessonWordsScreen(
                    state = shown,
                    visit = visit,
                    onIntent = {},
                    onReviewsOpen = {},
                    onHomeOpen = {},
                    onClose = {},
                )
            }
        }
    }

    private fun drawnBudgetLine(): String = composeRule
        .onNodeWithText("Las revisiones de frases", substring = true)
        .fetchSemanticsNode()
        .config[SemanticsProperties.Text]
        .single()
        .text

    @Test
    fun `studying again, the line of a spent budget names no day`() = runTest {
        readings.answerLesson(LessonReadingResult.Read(LessonReading(words = listOf(homeWord), keptCount = 0)))

        drawSpentBudget(studyAgain, phoneNow = afterMidnight - 3.hours)

        assertEquals(
            "Las revisiones de frases de hoy se agotaron. La próxima estará disponible a las 18:30.",
            drawnBudgetLine(),
        )
    }

    @Test
    fun `studying at first, the line of a spent budget names the server's day on a phone 3 hours fast`() = runTest {
        val lesson: LearnerSnapshot.Lesson = learnerLessonOf(readings = listOf(homeWord))
        learner.answerRead(LearnerReadResult.Read(learnerOf(lessons = listOf(lesson), readAt = beforeMidnight)))

        drawSpentBudget(firstStudy, phoneNow = beforeMidnight + 3.hours)

        assertEquals(
            "Las revisiones de frases de hoy se agotaron. La próxima estará disponible mañana a las 18:30.",
            drawnBudgetLine(),
        )
    }
}

private fun localInstantOf(local: LocalDateTime): Instant =
    Instant.fromEpochMilliseconds(local.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
