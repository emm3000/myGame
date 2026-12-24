package com.emm.mygame.feature.placement

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.intl.LocaleList
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.placement.PlacementBand
import com.emm.mygame.core.model.placement.PlacementChoice
import com.emm.mygame.core.testing.house
import com.emm.mygame.core.testing.walk
import com.emm.mygame.core.testing.walkMeaning
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import com.emm.mygame.core.ui.hasCopy
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en")
class PlacementLanguageTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val spanishPhase: CopyLanguage = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Scaffold)

    private val bothPhase: CopyLanguage = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Both)

    private val englishPhase: CopyLanguage = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.English)

    private val noScaffold: CopyLanguage = CopyLanguage(ScaffoldLanguage.None, ChromePhase.English)

    private val offered: PlacementUiState.Offered = PlacementUiState.Offered(PlacementRequest.Idle)

    private val lastWordChosen: PlacementUiState.Asking = PlacementUiState.Asking(
        band = PlacementBand.First,
        items = listOf(house, walk),
        scores = emptyList(),
        shownIndex = 1,
        chosen = mapOf(walk.word to walkMeaning),
        request = PlacementRequest.Idle,
    )

    private val placedOutResult: PlacementUiState.Closed = PlacementUiState.Closed(listOf(firstBandPassed))

    private fun askingOf(glosses: List<String>): PlacementUiState.Asking {
        val choices: List<PlacementChoice> = house.choices.zip(glosses) { choice: PlacementChoice, gloss: String ->
            choice.copy(gloss = gloss)
        }
        return lastWordChosen.copy(items = listOf(house.copy(choices = choices)), shownIndex = 0, chosen = emptyMap())
    }

    private fun localesOf(gloss: String): List<LocaleList> {
        val drawn: AnnotatedString = composeRule.onNode(hasText(gloss), useUnmergedTree = true)
            .fetchSemanticsNode()
            .config[SemanticsProperties.Text]
            .single()
        return drawn.spanStyles.mapNotNull { span: AnnotatedString.Range<SpanStyle> -> span.item.localeList }
    }

    private fun show(language: CopyLanguage?, state: PlacementUiState) {
        composeRule.setContent {
            ProvideCopyLanguage(language = language) {
                MyGameTheme {
                    PlacementScreen(state = state, onIntent = {}, onDone = {})
                }
            }
        }
    }

    private fun showOffer(language: CopyLanguage, state: PlacementOfferUiState) {
        composeRule.setContent {
            ProvideCopyLanguage(language = language) {
                MyGameTheme {
                    PlacementOfferRow(state = state, onPlacementOpen = {})
                }
            }
        }
    }

    private fun assertDrawn(vararg lines: String) {
        lines.forEach { line: String ->
            composeRule.onAllNodes(hasCopy(line), useUnmergedTree = true).onFirst().assertExists()
        }
    }

    private fun assertNotDrawn(vararg lines: String) {
        lines.forEach { line: String ->
            composeRule.onAllNodes(hasCopy(line), useUnmergedTree = true).assertCountEquals(0)
        }
    }

    @Test
    fun `draws the placement in Spanish in the Spanish phase`() {
        show(spanishPhase, offered)

        assertDrawn("Prueba de nivel", "Si la saltas, empiezas por la lección 1.")
        assertDrawn("Empezar la prueba", "Saltar la prueba")
        assertNotDrawn("Placement", "Skip it, and you start at lesson 1.", "Start the placement", "Skip the placement")
    }

    @Test
    fun `draws the placement in Spanish alone in the both phase`() {
        show(bothPhase, offered)

        assertDrawn("Prueba de nivel", "Si la saltas, empiezas por la lección 1.")
        assertDrawn("Empezar la prueba", "Saltar la prueba")
        assertNotDrawn("Placement", "Skip it, and you start at lesson 1.", "Start the placement", "Skip the placement")
    }

    @Test
    fun `draws the fixed copy in Spanish for an es player in the English phase`() {
        show(englishPhase, offered)

        assertDrawn("Prueba de nivel", "Si la saltas, empiezas por la lección 1.")
        assertDrawn("Empezar la prueba", "Saltar la prueba")
        assertNotDrawn("Placement", "Skip it, and you start at lesson 1.", "Start the placement", "Skip the placement")
    }

    @Test
    @Config(qualifiers = "es")
    fun `draws the placement in English under none`() {
        show(noScaffold, offered)

        assertDrawn("Placement", "Skip it, and you start at lesson 1.", "Start the placement", "Skip the placement")
        assertNotDrawn("Prueba de nivel", "Si la saltas, empiezas por la lección 1.", "Empezar la prueba")
    }

    @Test
    fun `draws the asked band in Spanish for an es player in the English phase`() {
        show(englishPhase, lastWordChosen)

        assertDrawn("BANDA 1", "Palabra 2 de 2", "¿Qué significa?", "Enviar la banda 1")
        assertNotDrawn("BAND 1", "Word 2 of 2", "What does it mean?", "Send band 1")
    }

    @Test
    @Config(qualifiers = "es")
    fun `draws the asked band in English under none`() {
        show(noScaffold, lastWordChosen)

        assertDrawn("BAND 1", "Word 2 of 2", "What does it mean?", "Send band 1")
        assertNotDrawn("BANDA 1", "Palabra 2 de 2", "¿Qué significa?", "Enviar la banda 1")
    }

    @Test
    fun `draws the result in Spanish for an es player in the English phase`() {
        show(englishPhase, placedOutResult)

        assertDrawn("Tu resultado", "Banda 1: 30 aciertos", "Superada: sus lecciones cuentan como sabidas.")
        assertNotDrawn("Your result", "Band 1: 30 right")
    }

    @Test
    @Config(qualifiers = "es")
    fun `draws the result in English under none`() {
        show(noScaffold, placedOutResult)

        assertDrawn("Your result", "Band 1: 30 right", "Placed out: its lessons count as known.")
        assertNotDrawn("Tu resultado", "Banda 1: 30 aciertos")
    }

    @Test
    fun `draws the unreadable placement in Spanish for an es player in the English phase`() {
        show(englishPhase, PlacementUiState.Failed)

        assertDrawn("No hemos podido leer tu prueba de nivel.", "Volver a intentarlo")
        assertNotDrawn("We couldn't read your placement.", "Try again")
    }

    @Test
    fun `draws the offer row in Spanish for an es player in the English phase`() {
        showOffer(englishPhase, PlacementOfferUiState.Offered)

        assertDrawn("Prueba de nivel", "Hacer la prueba de nivel")
        assertNotDrawn("Placement", "Take the placement")
    }

    @Test
    @Config(qualifiers = "es")
    fun `draws the offer row in English under none`() {
        showOffer(noScaffold, PlacementOfferUiState.Asking)

        assertDrawn("Placement", "Go on with the placement")
        assertNotDrawn("Prueba de nivel", "Seguir con la prueba de nivel")
    }

    @Test
    fun `each choice of the placement carries its gloss's language under none`() {
        val definitions: List<String> = listOf("a building where people live", "an animal that barks")

        show(noScaffold, askingOf(definitions))

        assertEquals(definitions.map { listOf(LocaleList("en")) }, definitions.map(::localesOf))
    }

    @Test
    fun `each choice of the placement carries its gloss's language under es`() {
        val glosses: List<String> = listOf("casa", "perro")

        show(spanishPhase, askingOf(glosses))

        assertEquals(glosses.map { listOf(LocaleList("es")) }, glosses.map(::localesOf))
    }

    @Test
    fun `the placement's choices carry no language while the scaffold is unknown`() {
        val glosses: List<String> = listOf("casa", "perro")

        show(language = null, askingOf(glosses))

        assertEquals(glosses.map { emptyList<LocaleList>() }, glosses.map(::localesOf))
    }
}
