package com.emm.mygame.feature.lessons.words

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class PracticeScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val ways: MutableList<String> = mutableListOf()

    private val hidden: LessonWordsUiState.OutLoud = LessonWordsUiState.OutLoud(
        words = listOf(homeWord, waterWord),
        index = 1,
        isSaid = false,
        isQuiet = false,
        shownSupport = null,
        voice = quietVoice,
        ownSentence = null,
        offersOwnSentence = false,
    )

    private val lastSaid: LessonWordsUiState.OutLoud = hidden.copy(isSaid = true)

    private fun draw(state: LessonWordsUiState, language: CopyLanguage? = null) {
        composeRule.setContent {
            MyGameTheme {
                ProvideCopyLanguage(language = language) {
                    LessonWordsScreen(
                        state = state,
                        visit = LessonVisit.Practice,
                        onIntent = {},
                        onReviewsOpen = { ways += "reviews" },
                        onHomeOpen = { ways += "home" },
                        onClose = { ways += "close" },
                    )
                }
            }
        }
    }

    private fun tapWayOn(label: String) {
        composeRule.onNode(hasTestTag(INK_PILL) and hasText(label)).performScrollTo().performClick()
    }

    @Test
    fun `the first sentence of a practice asks to say it whole`() {
        draw(hidden.copy(index = 0))

        composeRule.onAllNodesWithText("Di la frase entera").assertCountEquals(1)
    }

    @Test
    fun `a later sentence of a practice does not ask to say it whole`() {
        draw(hidden)

        composeRule.onAllNodesWithText("Di la frase entera").assertCountEquals(0)
    }

    @Test
    fun `the practice offers no own sentence once a sentence is shown`() {
        draw(lastSaid)

        composeRule.onNodeWithText("I drink water.").assertExists()
        composeRule.onAllNodesWithText("Escribe tu propia frase").assertCountEquals(0)
    }

    @Test
    fun `the last sentence of the practice goes back to where it was opened`() {
        draw(lastSaid)

        tapWayOn("Volver")

        assertEquals(listOf("close"), ways)
    }

    @Test
    fun `the close button closes the practice`() {
        draw(hidden)

        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        assertEquals(listOf("close"), ways)
    }

    @Test
    fun `the bar of the practice has one piece`() {
        draw(hidden)

        composeRule
            .onNode(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, onlyPartHalfDone))
            .assertExists()
    }

    @Test
    fun `the bar of the practice is empty while its words are read`() {
        draw(LessonWordsUiState.Loading)

        composeRule
            .onNode(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, onlyPartNotBegun))
            .assertExists()
    }

    @Test
    fun `with no word left, a heading says so over how many are kept, and one button goes back`() {
        draw(LessonWordsUiState.NothingToPractice(keptCount = 2))

        composeRule.onNode(hasText("No tienes palabras para practicar ahora.") and isHeading()).assertExists()
        composeRule.onNodeWithText("2 más están cerca de su repaso").assertExists()
        tapWayOn("Volver")

        assertEquals(listOf("close"), ways)
    }

    @Test
    fun `with no word left and none kept, no line counts the kept ones`() {
        draw(LessonWordsUiState.NothingToPractice(keptCount = 0))

        composeRule.onNodeWithText("No tienes palabras para practicar ahora.").assertExists()
        composeRule.onAllNodesWithText("cerca de su repaso", substring = true).assertCountEquals(0)
    }

    @Test
    fun `with no word left, the practice says so in English for a learner with no help language`() {
        draw(
            LessonWordsUiState.NothingToPractice(keptCount = 1),
            CopyLanguage(ScaffoldLanguage.None, ChromePhase.English),
        )

        composeRule.onNodeWithText("No words to work on now.").assertExists()
        composeRule.onNodeWithText("1 more is close to its review").assertExists()
        composeRule.onNodeWithText("Go back").assertExists()
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `with no word left, the way back is in view at font scale 2 on a 360 by 640 window`() {
        draw(LessonWordsUiState.NothingToPractice(keptCount = 2))

        composeRule.onNode(hasTestTag(INK_PILL) and hasText("Volver")).assertIsDisplayed()
    }

    private companion object {
        val onlyPartHalfDone: ProgressBarRangeInfo = ProgressBarRangeInfo(0.5f, 0f..1f)
        val onlyPartNotBegun: ProgressBarRangeInfo = ProgressBarRangeInfo(0f, 0f..1f)
    }
}
