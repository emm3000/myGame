package com.emm.mygame.feature.lessons.words

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.words.LearnerWordsResult
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeLearnerWordsRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PracticeMissedTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val missed: LessonVisit.PracticeMissed =
        LessonVisit.PracticeMissed(words = listOf(waterWord.id, homeWord.id))

    private val ways: MutableList<String> = mutableListOf()

    private fun TestScope.opened(answer: LearnerWordsResult): LessonWordsUiState {
        val words: FakeLearnerWordsRepository = FakeLearnerWordsRepository()
        words.answerWords(answer)
        val viewModel: LessonWordsViewModel =
            lessonWordsViewModelOf(FakeLearnerRepository(), visit = missed, words = words)
        runCurrent()
        return viewModel.state.value
    }

    @Test
    fun `the practice of the missed words takes them in the order they were missed, and no word to work on`() =
        runTest {
            val state: LessonWordsUiState = opened(
                wordsToWorkOnOf(
                    learnerWordOf(farmWord),
                    others = listOf(learnerWordOf(homeWord), learnerWordOf(waterWord)),
                ),
            )

            assertEquals(listOf(waterWord, homeWord), (state as? LessonWordsUiState.OutLoud)?.words)
        }

    @Test
    fun `a missed word the new read no longer sends is not practiced`() = runTest {
        val state: LessonWordsUiState = opened(wordsToWorkOnOf(others = listOf(learnerWordOf(homeWord))))

        assertEquals(listOf(homeWord), (state as? LessonWordsUiState.OutLoud)?.words)
    }

    @Test
    fun `with no missed word left to send, the practice says how many of them are kept`() = runTest {
        val state: LessonWordsUiState =
            opened(wordsToWorkOnOf(others = listOf(learnerWordOf(farmWord)), keptCount = 5))

        assertEquals(LessonWordsUiState.NothingToPractice(keptCount = 2), state)
    }

    @Test
    fun `the last sentence of the missed words goes back to where the practice was opened`() {
        composeRule.setContent {
            MyGameTheme {
                LessonWordsScreen(
                    state = LessonWordsUiState.OutLoud(
                        words = listOf(homeWord),
                        index = 0,
                        isSaid = true,
                        isQuiet = false,
                        shownSupport = null,
                        voice = quietVoice,
                        ownSentence = null,
                        offersOwnSentence = false,
                    ),
                    visit = missed,
                    onIntent = {},
                    onReviewsOpen = { ways += "reviews" },
                    onHomeOpen = { ways += "home" },
                    onClose = { ways += "close" },
                )
            }
        }

        composeRule.onNode(hasTestTag(INK_PILL)).performScrollTo().performClick()

        composeRule.onNode(hasTestTag(INK_PILL) and hasText("Volver")).assertExists()
        assertEquals(listOf("close"), ways)
    }
}
