package com.emm.mygame.feature.lessons.words

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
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
class LessonWordsLanguageTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val spanishPhase: CopyLanguage = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Scaffold)

    private val bothPhase: CopyLanguage = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Both)

    private val englishPhase: CopyLanguage = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.English)

    private val noScaffold: CopyLanguage = CopyLanguage(ScaffoldLanguage.None, ChromePhase.English)

    private val firstWord: LessonWordsUiState.Reading = LessonWordsUiState.Reading(
        number = 1,
        theme = "A day at work",
        words = listOf(homeWord, waterWord),
        index = 0,
        outLoudWords = listOf(homeWord, waterWord),
        keptCount = 0,
        shownSupport = null,
        voice = quietVoice,
    )

    private val lastWord: LessonWordsUiState.Reading = firstWord.copy(index = 1)

    private fun show(language: CopyLanguage, state: LessonWordsUiState = firstWord) {
        composeRule.setContent {
            ProvideCopyLanguage(language = language) {
                MyGameTheme {
                    LessonWordsScreen(
                        state = state,
                        visit = firstStudy,
                        onIntent = {},
                        onReviewsOpen = {},
                        onHomeOpen = {},
                        onClose = {},
                    )
                }
            }
        }
    }

    private fun assertDrawn(vararg lines: String) {
        lines.forEach { line: String ->
            composeRule.onAllNodes(isDrawn(line), useUnmergedTree = true).onFirst().assertExists()
        }
    }

    private fun assertNotDrawn(vararg lines: String) {
        lines.forEach { line: String ->
            composeRule.onAllNodes(isDrawn(line), useUnmergedTree = true).assertCountEquals(0)
        }
    }

    private fun isDrawn(line: String): SemanticsMatcher = hasText(line) or hasContentDescription(line, substring = true)

    private fun lineOf(text: String): DpRect =
        composeRule.onAllNodesWithText(text, useUnmergedTree = true).onFirst().getUnclippedBoundsInRoot()

    private fun assertEnglishOverSpanish(english: String, spanish: String) {
        assertTrue("$english over $spanish", lineOf(english).bottom <= lineOf(spanish).top)
    }

    @Test
    fun `draws the lesson's words in Spanish in the Spanish phase`() {
        show(spanishPhase)

        assertDrawn("Siguiente palabra")
        assertNotDrawn("Next word")
    }

    @Test
    fun `a word draws no title, theme or place in the list in Spanish`() {
        show(spanishPhase)

        assertDrawn("home hogar")
        assertNotDrawn(*droppedLines)
    }

    @Test
    fun `a word draws no title, theme or place in the list under none`() {
        show(noScaffold)

        assertDrawn("home hogar")
        assertNotDrawn(*droppedLines)
    }

    @Test
    fun `a word draws no title, theme or place in the list in both languages at once`() {
        show(bothPhase)

        assertDrawn("home hogar")
        assertNotDrawn(*droppedLines)
    }

    @Test
    fun `draws English over Spanish in the both phase`() {
        show(bothPhase)

        assertEnglishOverSpanish("Next word", "Siguiente palabra")
    }

    @Test
    fun `draws the lesson's words in English in the English phase`() {
        show(englishPhase)

        assertDrawn("Next word", "home hogar")
        assertNotDrawn("Siguiente palabra")
    }

    @Test
    @Config(qualifiers = "es")
    fun `draws the lesson's words in English under none`() {
        show(noScaffold, lastWord)

        assertDrawn("Now say them out loud")
        assertNotDrawn("Ahora dilas en voz alta")
    }

    @Test
    fun `draws the fixed copy in Spanish for an es player in the English phase`() {
        show(englishPhase, LessonWordsUiState.NothingToRead)

        assertDrawn("Continuar")
        assertNotDrawn("Continue")
    }

    @Test
    fun `draws the unreachable words in Spanish with the retry in English in the English phase`() {
        show(englishPhase, LessonWordsUiState.Failed)

        assertDrawn("Try again", "No hemos podido hablar con el servidor. Vuelve a intentarlo en un momento.")
        assertNotDrawn("Volver a intentarlo", "We could not reach the server. Try again in a moment.")
    }

    @Test
    fun `draws nothing to read English over Spanish in the both phase`() {
        show(bothPhase, LessonWordsUiState.NothingToRead)

        assertEnglishOverSpanish("No words to read now.", "Ahora no hay palabras para leer.")
    }

    @Test
    fun `one word kept for its review reads in the singular in Spanish`() {
        show(spanishPhase, firstWord.copy(keptCount = 1))

        assertDrawn("1 más está cerca de su repaso")
    }

    @Test
    fun `one word kept for its review reads in the singular in English`() {
        show(englishPhase, firstWord.copy(keptCount = 1))

        assertDrawn("1 more is close to its review")
    }

    private companion object {
        val droppedLines: Array<String> =
            arrayOf("Lección 1", "Lesson 1", "A day at work", "Palabra 1 de 2", "Word 1 of 2")
    }
}
