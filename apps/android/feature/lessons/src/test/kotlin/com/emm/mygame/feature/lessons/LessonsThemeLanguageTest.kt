package com.emm.mygame.feature.lessons

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.intl.LocaleList
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.time.Duration

@RunWith(RobolectricTestRunner::class)
class LessonsThemeLanguageTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val theme: String = "A day at work"

    private val otherLesson: LearnerSnapshot.Lesson = learnerLessonOf(theme = "Greetings")

    private fun show(read: LearnerSnapshot) {
        val state: LessonsUiState =
            read.contentAt(readInstant, Duration.ZERO, LessonsTaps.none.copy(selected = firstLesson))
        composeRule.setContent {
            MyGameTheme {
                LessonsScreen(state = state, onIntent = {}, onLessonOpen = {}, onTextOpen = {}, onReviewsOpen = {})
            }
        }
    }

    private fun themeLocale(): LocaleList? {
        val line: AnnotatedString = composeRule.onNodeWithText(theme, useUnmergedTree = true)
            .fetchSemanticsNode()
            .config[SemanticsProperties.Text]
            .single()
        return line.spanStyles.single().item.localeList
    }

    @Test
    fun `reads a lesson row's theme in English`() {
        show(learnerOf(lessons = listOf(otherLesson, learnerLessonOf(id = secondLesson, theme = theme))))

        assertEquals(LocaleList("en"), themeLocale())
    }

    @Test
    fun `reads a studied lesson's theme in English`() {
        show(
            learnerOf(
                lessons = listOf(
                    learnerLessonOf(id = secondLesson, isStudied = true, theme = theme),
                    otherLesson,
                ),
            ),
        )

        assertEquals(LocaleList("en"), themeLocale())
    }

    @Test
    fun `reads the shown lesson's theme in English`() {
        show(learnerOf(lessons = listOf(learnerLessonOf(theme = theme))))

        assertEquals(LocaleList("en"), themeLocale())
    }
}
