package com.emm.mygame.feature.learning.wordlist

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.intl.LocaleList
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import com.emm.mygame.feature.learning.words.WordGroup
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class WordListScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val sentIntents: MutableList<WordListIntent> = mutableListOf()

    private val deadline: WordListUiState.ListedWord =
        listedWord("deadline", "fecha límite", before = "We're not going to make the ", after = ".")

    private val canListen: WordListUiState.Listen = WordListUiState.Listen(canListen = true, sounding = null)

    private val listen: SemanticsMatcher = hasText("Escuchar") and hasClickAction()

    private fun show(
        state: WordListUiState,
        group: WordGroup = WordGroup.ToWorkOn,
        language: CopyLanguage = inSpanish,
    ) {
        composeRule.setContent {
            MyGameTheme {
                ProvideCopyLanguage(language = language) {
                    WordListScreen(group = group, state = state, onIntent = { intent -> sentIntents += intent })
                }
            }
        }
    }

    private fun listing(vararg words: WordListUiState.ListedWord, keptCount: Int = 0): WordListUiState.Content =
        WordListUiState.Content(words = words.toList(), keptCount = keptCount, listen = canListen)

    private fun line(text: String): SemanticsMatcher = hasText(text, substring = false)

    private fun drawnCount(text: String): Int =
        composeRule.onAllNodes(hasText(text, substring = true), useUnmergedTree = true).fetchSemanticsNodes().size

    private fun drawn(text: String): AnnotatedString =
        composeRule.onNode(line(text), useUnmergedTree = true).fetchSemanticsNode()
            .config[SemanticsProperties.Text].single()

    private fun AnnotatedString.partsIn(language: LocaleList): String =
        spanStyles.filter { range -> range.item.localeList == language }
            .joinToString(separator = "") { range -> text.substring(range.start, range.end) }

    @Test
    fun `a row is the word, its meaning, its sentence and Listen`() {
        show(listing(deadline))

        listOf("deadline", "fecha límite", "We're not going to make the deadline.").forEach { text: String ->
            composeRule.onNode(line(text), useUnmergedTree = true).assertIsDisplayed()
        }
        composeRule.onNode(listen).assertIsDisplayed()
    }

    @Test
    fun `the word and its sentence are read aloud as English, the meaning in the help language`() {
        show(listing(deadline))

        assertEquals("deadline", drawn("deadline").partsIn(LocaleList("en")))
        assertEquals(DEADLINE_SENTENCE, drawn(DEADLINE_SENTENCE).partsIn(LocaleList("en")))
        assertEquals("fecha límite", drawn("fecha límite").partsIn(LocaleList("es")))
    }

    @Test
    fun `the sentence carries no support on its other words`() {
        val supported: WordListUiState.ListedWord = deadline.copy(
            sentence = deadline.sentence.map { piece: KeepGoingSpan ->
                if (piece.isReadWord) piece else piece.copy(span = piece.span.copy(support = goingSupport))
            },
        )

        show(listing(supported))

        assertEquals(0, drawnCount("ir a"))
    }

    @Test
    fun `a tap on Listen asks for that word's sentence`() {
        show(listing(deadline))

        composeRule.onNode(listen).performClick()

        assertEquals(listOf(WordListIntent.ListenTapped(WordId("deadline"))), sentIntents)
    }

    @Test
    fun `a phone with no voice still shows the row`() {
        show(listing(deadline).copy(listen = WordListUiState.Listen(canListen = false, sounding = null)))

        composeRule.onNode(line(DEADLINE_SENTENCE), useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNode(hasText(NO_VOICE, substring = true), useUnmergedTree = true).assertExists()
    }

    @Test
    fun `a list says how many of its words are kept for their review`() {
        show(listing(deadline, keptCount = 2))

        composeRule.onNode(line("2 más están cerca de su repaso")).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `one word kept reads in the singular in Spanish`() {
        show(listing(deadline, keptCount = 1))

        composeRule.onNode(line("1 más está cerca de su repaso")).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `one word kept reads in the singular in English`() {
        show(listing(deadline, keptCount = 1), language = inEnglish)

        composeRule.onNode(line("1 more is close to its review")).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `a list with every word kept says so and draws no word`() {
        show(listing(keptCount = 3))

        composeRule.onNode(line(ALL_THREE_KEPT)).assertIsDisplayed()
        composeRule.onAllNodes(listen).assertCountEquals(0)
    }

    @Test
    fun `one word kept of one reads in the singular in Spanish`() {
        show(listing(keptCount = 1))

        composeRule.onNode(line(ONE_KEPT_IN_SPANISH)).assertIsDisplayed()
    }

    @Test
    fun `one word kept of one reads in the singular in English`() {
        show(listing(keptCount = 1), language = inEnglish)

        composeRule.onNode(line(ONE_KEPT_IN_ENGLISH)).assertIsDisplayed()
    }

    @Test
    fun `an empty list says so`() {
        show(listing())

        composeRule.onNode(line("Ahora no hay palabras aquí.")).assertIsDisplayed()
        composeRule.onAllNodes(hasText(ALL_THREE_KEPT, substring = true)).assertCountEquals(0)
    }

    @Test
    fun `each list is titled by its name, as a heading`() {
        val titles: Map<WordGroup, String> = mapOf(
            WordGroup.ToWorkOn to "Palabras para practicar",
            WordGroup.CanRead to "Puedes leer",
            WordGroup.CanName to "Puedes nombrar",
            WordGroup.Learned to "Aprendidas",
        )
        var shownGroup: WordGroup by mutableStateOf(WordGroup.ToWorkOn)
        composeRule.setContent {
            MyGameTheme {
                ProvideCopyLanguage(language = inSpanish) {
                    WordListScreen(group = shownGroup, state = listing(deadline), onIntent = {})
                }
            }
        }

        titles.forEach { (group: WordGroup, title: String) ->
            shownGroup = group
            composeRule.waitForIdle()
            composeRule.onNode(line(title) and isHeading()).assertExists()
        }
    }

    @Test
    fun `a failed read offers a retry`() {
        show(WordListUiState.Failed)

        composeRule.onNode(hasText("Volver a intentarlo") and hasClickAction()).performClick()

        assertEquals(listOf(WordListIntent.RetryTapped), sentIntents)
    }

    @Test
    @Config(qualifiers = "es-w360dp-h640dp", fontScale = 2.0f)
    fun `every word kept is said in view at font scale 2 on a 360 by 640 window`() {
        show(listing(keptCount = 3), language = inBoth)

        composeRule.onNode(line(ALL_THREE_KEPT)).assertIsDisplayed()
    }

    private fun listedWord(word: String, meaning: String, before: String, after: String): WordListUiState.ListedWord =
        WordListUiState.ListedWord(
            id = WordId(word),
            word = word,
            meaning = LearnerWords.Meaning(text = meaning, language = WordSupport.Language.Spanish),
            sentence = listOf(before to false, word to true, after to false).map { (text: String, isRead: Boolean) ->
                KeepGoingSpan(span = FrameSpan(text = text, support = null), isReadWord = isRead)
            },
        )

    private companion object {
        val inSpanish: CopyLanguage = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Scaffold)
        val inBoth: CopyLanguage = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Both)
        val inEnglish: CopyLanguage = CopyLanguage(ScaffoldLanguage.None, ChromePhase.English)
        val goingSupport: WordSupport =
            WordSupport(shown = WordSupport.Shown.Beside, text = "ir a", language = WordSupport.Language.Spanish)
        const val DEADLINE_SENTENCE: String = "We're not going to make the deadline."
        const val ALL_THREE_KEPT: String =
            "3 palabras de aquí están cerca de su repaso. Las verás después del repaso."
        const val ONE_KEPT_IN_SPANISH: String =
            "1 palabra de aquí está cerca de su repaso. La verás después del repaso."
        const val ONE_KEPT_IN_ENGLISH: String = "1 word here is close to its review. You'll see it after the review."
        const val NO_VOICE: String = "no puede usar una voz de inglés"
    }
}
