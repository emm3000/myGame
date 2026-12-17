package com.emm.mygame.feature.lessons.text

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.intl.LocaleList
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.feature.lessons.LessonsScreen
import com.emm.mygame.feature.lessons.LessonsUiState
import com.emm.mygame.feature.lessons.learnerOf
import com.emm.mygame.feature.lessons.lessonsContentOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w360dp-h800dp")
class LessonsTextTitleLanguageTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val title: String = courseText.title

    private val openText: LearnerSnapshot.TextTitle =
        LearnerSnapshot.TextTitle(id = TextId("text-1"), title = title, fromLesson = LessonId("lesson-1"))

    private fun titleLocale(): LocaleList? {
        val line: AnnotatedString = composeRule.onNodeWithText(title, useUnmergedTree = true)
            .fetchSemanticsNode()
            .config[SemanticsProperties.Text]
            .single()
        return line.spanStyles.single().item.localeList
    }

    @Test
    fun `reads a text node's title in English`() {
        val state: LessonsUiState = lessonsContentOf(learnerOf(texts = listOf(openText)))
        composeRule.setContent {
            MyGameTheme {
                LessonsScreen(state = state, onIntent = {}, onLessonOpen = {}, onTextOpen = {}, onReviewsOpen = {})
            }
        }

        assertEquals(LocaleList("en"), titleLocale())
    }

    @Test
    fun `reads the text page's title in English`() {
        composeRule.setContent {
            MyGameTheme {
                LessonsTextScreen(
                    state = LessonsTextUiState.Reading(courseText, tapped = null, open = null),
                    onIntent = {},
                    onLessonsOpen = {},
                )
            }
        }

        assertEquals(LocaleList("en"), titleLocale())
    }
}
