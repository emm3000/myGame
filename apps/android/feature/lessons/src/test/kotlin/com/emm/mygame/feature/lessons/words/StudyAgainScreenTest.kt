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
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.intl.LocaleList
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class StudyAgainScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<LessonWordsIntent> = mutableListOf()

    private var reviewsOpenCount: Int = 0

    private var homeOpenCount: Int = 0

    private var closeCount: Int = 0

    private val twoKept: LessonWordsUiState.Reading = LessonWordsUiState.Reading(
        number = studyAgain.number,
        theme = studyAgain.theme,
        words = listOf(homeWord, waterWord),
        index = 0,
        outLoudWords = listOf(homeWord, waterWord),
        keptCount = 2,
        shownSupport = null,
        voice = quietVoice,
    )

    private val lastSaid: LessonWordsUiState.OutLoud = twoKept.outLoud().copy(index = 1, isSaid = true)

    private val everyWordKept: LessonWordsUiState.EveryWordKept =
        LessonWordsUiState.EveryWordKept(number = studyAgain.number, theme = studyAgain.theme)

    private fun draw(state: LessonWordsUiState, visit: LessonVisit = studyAgain) {
        composeRule.setContent {
            MyGameTheme {
                LessonWordsScreen(
                    state = state,
                    visit = visit,
                    onIntent = { intent: LessonWordsIntent -> intents += intent },
                    onReviewsOpen = { reviewsOpenCount += 1 },
                    onHomeOpen = { homeOpenCount += 1 },
                    onClose = { closeCount += 1 },
                )
            }
        }
    }

    private fun goHome() {
        composeRule.onNode(hasTestTag(INK_PILL) and hasText("Ir a Inicio")).performScrollTo().performClick()
    }

    private fun localeOf(line: String): LocaleList? = composeRule.onNodeWithText(line, useUnmergedTree = true)
        .fetchSemanticsNode()
        .config[SemanticsProperties.Text]
        .single()
        .spanStyles
        .singleOrNull()
        ?.item
        ?.localeList

    @Test
    fun `the lesson says how many words are kept for their review`() {
        draw(twoKept)

        composeRule.onNodeWithText("2 más están cerca de su repaso").assertExists()
    }

    @Test
    fun `a lesson that keeps no word says nothing of it`() {
        draw(twoKept.copy(keptCount = 0))

        composeRule.onAllNodesWithText("cerca de su repaso", substring = true).assertCountEquals(0)
    }

    @Test
    fun `a lesson with every word kept says so and offers the way home`() {
        draw(everyWordKept)

        composeRule.onNodeWithText("Estas palabras están cerca de su repaso").assertExists()
        goHome()

        assertEquals(listOf(1, 0, 0), listOf(homeOpenCount, closeCount, reviewsOpenCount))
    }

    @Test
    fun `a lesson with every word kept keeps its title, a heading, over its theme in English`() {
        draw(everyWordKept)

        composeRule.onNode(hasText("Lección 3") and isHeading()).assertExists()
        assertEquals(LocaleList("en"), localeOf("A day at work"))
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `the way home of a lesson with every word kept is in view at font scale 2 on a 360 by 640 window`() {
        draw(everyWordKept)

        composeRule.onNode(hasTestTag(INK_PILL) and hasText("Ir a Inicio")).assertIsDisplayed()
    }

    @Test
    fun `the last sentence leads home and not to the reviews`() {
        draw(lastSaid)

        composeRule.onAllNodesWithText("Empezar los repasos").assertCountEquals(0)
        goHome()

        assertEquals(listOf(1, 0, 0), listOf(homeOpenCount, closeCount, reviewsOpenCount))
    }

    @Test
    fun `the bar of a lesson studied again has two pieces`() {
        draw(lastSaid.copy(isSaid = false))

        composeRule
            .onNode(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, secondOfTwoHalfDone))
            .assertExists()
    }

    @Test
    fun `a failed read offers a retry`() {
        draw(LessonWordsUiState.Failed)

        composeRule.onNodeWithText("Volver a intentarlo").performClick()

        assertEquals(listOf<LessonWordsIntent>(LessonWordsIntent.RetryTapped), intents)
    }

    private companion object {
        val secondOfTwoHalfDone: ProgressBarRangeInfo = ProgressBarRangeInfo(1.5f / 2, 0f..1f)
    }
}
