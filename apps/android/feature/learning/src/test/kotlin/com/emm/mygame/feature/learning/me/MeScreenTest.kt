package com.emm.mygame.feature.learning.me

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import com.emm.mygame.core.designsystem.art.SEAL
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot.WordStanding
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
class MeScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val opened: MutableList<String> = mutableListOf()

    private val sentIntents: MutableList<MeIntent> = mutableListOf()

    private val listsOpened: MutableList<WordGroup> = mutableListOf()

    private val navigation: MeNavigation = MeNavigation(
        onSettingsOpen = { opened += "settings" },
        onHomeOpen = { opened += "home" },
        onListOpen = { group: WordGroup -> listsOpened += group },
    )

    private val keptOfEach: LearnerWords.KeptCounts = LearnerWords.KeptCounts(recall = 37, hold = 120, retained = 1199)

    private val manyInEach: LearnerWords = wordsOf(
        wordIn(WordStanding.Recall),
        wordIn(WordStanding.Hold),
        example,
        toWorkOn = listOf(wordIn(WordStanding.Recall)),
        toWorkOnKeptCount = 2,
        keptCounts = keptOfEach,
    )

    private val oneInEach: LearnerWords = wordsOf(
        wordIn(WordStanding.Recall),
        wordIn(WordStanding.Hold),
        example,
        toWorkOn = listOf(example),
    )

    private val settingsDoor: SemanticsMatcher = hasText("Ajustes") and hasClickAction()

    private val english: LocaleList = LocaleList("en")

    private fun show(words: LearnerWords, language: CopyLanguage = inSpanish) {
        show(words.toMe(), language)
    }

    private fun show(state: MeUiState, language: CopyLanguage = inSpanish) {
        composeRule.setContent { Me(state, language) }
    }

    @Composable
    private fun Me(state: MeUiState, language: CopyLanguage) {
        MyGameTheme {
            ProvideCopyLanguage(language = language) {
                MeScreen(state = state, onIntent = { intent -> sentIntents += intent }, navigation = navigation)
            }
        }
    }

    private fun assertRow(title: String, line: String) {
        composeRule.onNode(hasText(title) and hasText(line)).performScrollTo().assertIsDisplayed()
    }

    private fun assertNone(vararg lines: String) {
        lines.forEach { line: String ->
            composeRule.onAllNodes(hasText(line, substring = true), useUnmergedTree = true).assertCountEquals(0)
        }
    }

    private fun lineOf(text: String): SemanticsNodeInteraction =
        composeRule.onNode(hasText(text, substring = false), useUnmergedTree = true)

    private fun drawn(text: String): AnnotatedString =
        lineOf(text).fetchSemanticsNode().config[SemanticsProperties.Text].single()

    private fun AnnotatedString.partsWhere(isWanted: (SpanStyle) -> Boolean): String =
        spanStyles.filter { range -> isWanted(range.item) }
            .joinToString(separator = "") { range -> text.substring(range.start, range.end) }

    @Test
    fun `each group is a count and what it says of its words, in one stop for a screen reader`() {
        show(manyInEach)

        assertRow("Palabras para practicar: 3", "Las fallas a menudo.")
        assertRow("Puedes leer: 38", "Sabes qué significan al oírlas o leerlas.")
        assertRow("Puedes nombrar: 121", "Las escribes a partir de su significado.")
        assertRow("Aprendidas: 1\u202F200", "Las recordaste una semana o más después de un repaso.")
    }

    @Test
    fun `each group is counted in English for a learner with no help language`() {
        show(manyInEach, inEnglish)

        assertRow("Words to work on: 3", "You keep missing them.")
        assertRow("Can read: 38", "You know what they mean when you hear them or read them.")
        assertRow("Can name: 121", "You can write them from their meaning.")
        assertRow("Learned: 1\u202F200", "You still knew them a week or more after a review.")
    }

    @Test
    fun `one word in a group reads in the singular in Spanish`() {
        show(oneInEach)

        assertRow("Palabras para practicar: 1", "La fallas a menudo.")
        assertRow("Puedes leer: 1", "Sabes qué significa al oírla o leerla.")
        assertRow("Puedes nombrar: 1", "La escribes a partir de su significado.")
        assertRow("Aprendidas: 1", "La recordaste una semana o más después de un repaso.")
    }

    @Test
    fun `one word in a group reads in the singular in English`() {
        show(oneInEach, inEnglish)

        assertRow("Words to work on: 1", "You keep missing it.")
        assertRow("Can read: 1", "You know what it means when you hear it or read it.")
        assertRow("Can name: 1", "You can write it from its meaning.")
        assertRow("Learned: 1", "You still knew it a week or more after a review.")
    }

    @Test
    fun `a group with no word is not drawn`() {
        show(wordsOf(wordIn(WordStanding.Recall)))

        assertRow("Puedes leer: 1", "Sabes qué significa al oírla o leerla.")
        assertNone("Palabras para practicar", "Puedes nombrar", "Aprendidas")
    }

    @Test
    fun `each group is a door to its list`() {
        show(manyInEach)

        val titles: List<String> =
            listOf("Palabras para practicar: 3", "Puedes leer: 38", "Puedes nombrar: 121", "Aprendidas: 1\u202F200")
        titles.forEach { title: String ->
            composeRule.onNode(hasText(title) and hasClickAction()).performScrollTo().performClick()
        }

        assertEquals(WordGroup.entries.toList(), listsOpened)
    }

    @Test
    fun `the last words learned are each an achievement, in its sentence`() {
        show(wordsOf(example, pickUp, learnedLast = listOf(pickUp, example)))

        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SEAL), useUnmergedTree = true).assertCountEquals(2)
        listOf("pick up", PICK_UP_SENTENCE, "example", EXAMPLE_SENTENCE).forEach { line: String ->
            lineOf(line).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun `a learned word stands out in its sentence, read aloud as English`() {
        show(wordsOf(pickUp, learnedLast = listOf(pickUp)))

        val sentence: AnnotatedString = drawn(PICK_UP_SENTENCE)
        assertEquals("pick up", sentence.partsWhere { style -> style.fontWeight == FontWeight.SemiBold })
        assertEquals(PICK_UP_SENTENCE, sentence.partsWhere { style -> style.localeList == english })
        assertEquals("pick up", drawn("pick up").partsWhere { style -> style.localeList == english })
    }

    @Test
    fun `a learner who has learned none sees no block of words learned`() {
        show(wordsOf(wordIn(WordStanding.Recall)))

        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SEAL), useUnmergedTree = true).assertCountEquals(0)
        assertNone("Aprendidas", "Palabras que aprendiste", "Lo último que aprendiste.")
    }

    @Test
    fun `a screen reader hears Learned for the count alone in Spanish`() {
        show(wordsOf(example, learnedLast = listOf(example)))

        composeRule.onAllNodes(hasText("Aprendidas", substring = true)).assertCountEquals(1)
        composeRule.onNode(hasText("Palabras que aprendiste") and isHeading()).assertExists()
    }

    @Test
    fun `a screen reader hears Learned for the count alone in English`() {
        show(wordsOf(example, learnedLast = listOf(example)), inEnglish)

        composeRule.onAllNodes(hasText("Learned", substring = true)).assertCountEquals(1)
        composeRule.onNode(hasText("Words you learned") and isHeading()).assertExists()
    }

    @Test
    fun `every title is a heading`() {
        show(wordsOf(example, learnedLast = listOf(example)))

        listOf("Yo", "Palabras que aprendiste", "Tus palabras").forEach { title: String ->
            composeRule.onNode(hasText(title, substring = false) and isHeading()).assertExists()
        }
    }

    @Test
    fun `a new account is told when its words come, with the way to Home`() {
        show(wordsOf())

        lineOf("Tus palabras llegan aquí después de sus primeros repasos.").assertIsDisplayed()
        composeRule.onNode(hasText("Ir a Inicio") and hasClickAction()).performClick()
        assertEquals(listOf("home"), opened)
    }

    @Test
    fun `a failed read offers a retry and leaves the door to Settings`() {
        show(MeUiState.Failed)

        composeRule.onNode(hasText("Volver a intentarlo") and hasClickAction()).performClick()
        composeRule.onNode(settingsDoor).performClick()

        assertEquals(listOf(MeIntent.RetryTapped), sentIntents)
        assertEquals(listOf("settings"), opened)
    }

    @Test
    fun `a read again that fails offers a retry above the counts`() {
        show(manyInEach.toMe().copy(lastRead = MeUiState.LastRead.Failed))

        assertRow("Puedes leer: 38", "Sabes qué significan al oírlas o leerlas.")
        composeRule.onNode(hasText("Volver a intentarlo") and hasClickAction()).performScrollTo().performClick()

        assertEquals(listOf(MeIntent.RetryTapped), sentIntents)
    }

    @Test
    fun `while Me reads again after Try again, it says so and no count takes the place of Try again`() {
        val failed: MeUiState.Content = manyInEach.toMe().copy(lastRead = MeUiState.LastRead.Failed)
        val state: MutableState<MeUiState> = mutableStateOf(failed)
        composeRule.setContent { Me(state.value, inSpanish) }
        val placeOfTryAgain: Rect =
            composeRule.onNode(hasText("Volver a intentarlo") and hasClickAction()).fetchSemanticsNode().boundsInRoot
        composeRule.mainClock.autoAdvance = false

        state.value = failed.copy(lastRead = MeUiState.LastRead.Reading)
        val countsWhileReading: List<Rect> = List(FRAMES_WHILE_READING) {
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.onNode(hasText("Palabras para practicar: 3")).fetchSemanticsNode().boundsInRoot
        }

        composeRule.onNode(hasContentDescription("Estamos leyendo tus palabras…")).assertIsDisplayed()
        assertEquals(emptyList<Rect>(), countsWhileReading.filter(placeOfTryAgain::overlaps))
    }

    @Test
    fun `the first read is announced and leaves the door to Settings`() {
        show(MeUiState.Loading)

        composeRule.onNode(hasContentDescription("Estamos leyendo tus palabras…")).assertExists()
        composeRule.onNode(settingsDoor).performClick()
        assertEquals(listOf("settings"), opened)
    }

    @Test
    @Config(qualifiers = "es-w360dp-h640dp", fontScale = 2.0f)
    fun `the door to Settings is in view at font scale 2 on a 360 by 640 window`() {
        show(manyInEach, inBoth)

        composeRule.onNode(settingsDoor).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "es-w360dp-h640dp", fontScale = 2.0f)
    fun `a new account's way to Home is in view at font scale 2 on a 360 by 640 window`() {
        show(wordsOf())

        composeRule.onNode(hasText("Ir a Inicio") and hasClickAction()).assertIsDisplayed()
    }

    private companion object {
        val inSpanish: CopyLanguage = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Scaffold)
        val inBoth: CopyLanguage = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Both)
        val inEnglish: CopyLanguage = CopyLanguage(ScaffoldLanguage.None, ChromePhase.English)
        const val FRAMES_WHILE_READING: Int = 60
        const val EXAMPLE_SENTENCE: String = "Can you give me an example?"
        const val PICK_UP_SENTENCE: String = "Can you pick up the kids from school?"
    }
}
