package com.emm.mygame.feature.lessons

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.unit.DpRect
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en")
class LessonsLanguageTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val spanishPhase: CopyLanguage = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Scaffold)

    private val bothPhase: CopyLanguage = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Both)

    private val englishPhase: CopyLanguage = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.English)

    private val noScaffold: CopyLanguage = CopyLanguage(ScaffoldLanguage.None, ChromePhase.English)

    private val spanishRefusal: String = "Ya estudiaste esa lección: sus palabras están en tu repaso."

    private val englishRefusal: String = "You already studied that lesson: its words are in your reviews."

    private val twoLessons: LessonsUiState.Content =
        lessonsContentOf(learnerOf(lessons = listOf(learnerLessonOf(), learnerLessonOf(id = secondLesson))))

    private val refusedStart: LessonsUiState.Content = twoLessons.copy(
        start = LessonsUiState.LessonRequestStatus.Refused(
            firstLesson,
            LessonsUiState.StartRefusal.LessonAlreadyStudied,
        ),
    )

    private fun show(language: CopyLanguage, state: LessonsUiState = twoLessons) {
        composeRule.setContent {
            ProvideCopyLanguage(language = language) {
                MyGameTheme {
                    LessonsScreen(
                        state = state,
                        onIntent = {},
                        onLessonOpen = {},
                        onTextOpen = {},
                        onReviewsOpen = {},
                    )
                }
            }
        }
    }

    private fun assertDrawn(vararg lines: String) {
        lines.forEach { line: String ->
            composeRule.onAllNodesWithText(line, useUnmergedTree = true).onFirst().assertExists()
        }
    }

    private fun assertNotDrawn(vararg lines: String) {
        lines.forEach { line: String ->
            composeRule.onAllNodesWithText(line, useUnmergedTree = true).assertCountEquals(0)
        }
    }

    private fun lineOf(text: String): DpRect =
        composeRule.onAllNodesWithText(text, useUnmergedTree = true).onFirst().getUnclippedBoundsInRoot()

    private fun assertEnglishOverSpanish(english: String, spanish: String) {
        assertTrue("$english over $spanish", lineOf(english).bottom <= lineOf(spanish).top)
    }

    @Test
    fun `draws Learn in Spanish in the Spanish phase`() {
        show(spanishPhase)

        assertDrawn("Aprender", "Lección 1", "Estudiar la lección 1", "Lecciones", "5 palabras")
        assertNotDrawn("Learn", "Lesson 1", "Study lesson 1", "Lessons", "5 words")
    }

    @Test
    fun `draws English over Spanish in the both phase`() {
        show(bothPhase)

        assertEnglishOverSpanish("Learn", "Aprender")
        assertEnglishOverSpanish("Lesson 1", "Lección 1")
        assertEnglishOverSpanish("5 words", "5 palabras")
        assertEnglishOverSpanish("Study lesson 1", "Estudiar la lección 1")
        assertEnglishOverSpanish("Lessons", "Lecciones")
    }

    @Test
    fun `reads the lessons' section title as one heading, English then Spanish, in the both phase`() {
        show(bothPhase)

        composeRule.onNode(isHeading() and hasText("Lessons")).assertTextEquals("Lessons", "Lecciones")
    }

    @Test
    fun `draws Learn in English in the English phase`() {
        show(englishPhase)

        assertDrawn("Learn", "Lesson 1", "Study lesson 1", "Lessons", "5 words")
        assertNotDrawn("Aprender", "Lección 1", "Lecciones", "5 palabras")
    }

    @Test
    @Config(qualifiers = "es")
    fun `draws Learn in English under none`() {
        show(noScaffold, refusedStart)

        assertDrawn("Learn", "Lesson 1", "Lessons", englishRefusal)
        assertNotDrawn("Aprender", "Lección 1", "Lecciones", spanishRefusal)
    }

    @Test
    fun `draws the fixed copy in Spanish for an es player in the English phase`() {
        show(englishPhase, refusedStart)

        assertDrawn(spanishRefusal)
        assertNotDrawn(englishRefusal)
    }

    @Test
    fun `draws the fixed copy in Spanish alone in the both phase`() {
        show(bothPhase, refusedStart)

        assertDrawn(spanishRefusal)
        assertNotDrawn(englishRefusal)
    }

    @Test
    fun `draws an unreachable Learn in Spanish with the retry in English in the English phase`() {
        show(englishPhase, LessonsUiState.Failed)

        assertDrawn("Learn", "Try again", "No hemos podido hablar con el servidor. Vuelve a intentarlo en un momento.")
        assertNotDrawn("Volver a intentarlo", "We could not reach the server. Try again in a moment.")
    }
}
