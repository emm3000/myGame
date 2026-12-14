package com.emm.mygame.feature.town.guidance

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.town.TownRegistered
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.model.town.building.TownBuildingKind
import com.emm.mygame.core.model.town.guidance.TipKind
import com.emm.mygame.feature.town.TownIntent
import com.emm.mygame.feature.town.TownRequests
import com.emm.mygame.feature.town.TownScreen
import com.emm.mygame.feature.town.TownUiState
import com.emm.mygame.feature.town.contentAt
import com.emm.mygame.feature.town.readInstant
import com.emm.mygame.feature.town.townOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.time.Duration

@RunWith(RobolectricTestRunner::class)
class TownGuidanceScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<TownIntent> = mutableListOf()

    @Test
    fun `shows the tip under its heading`() {
        show(townOf(tip = TipKind.Office), place = TownBuildingKind.Office)

        composeRule.onNodeWithText("CONSEJO").performScrollTo().assertExists()
        composeRule.onNodeWithText(
            "En la oficina puedes contratar trabajadores y camiones. Envíalos a trabajos en el mapa.",
        ).assertExists()
    }

    @Test
    fun `shows no tip when the api names none`() {
        show(townOf(tip = null), place = TownBuildingKind.School)

        composeRule.onAllNodesWithText("CONSEJO").assertCountEquals(0)
    }

    @Test
    fun `shows each tip by its own line`() {
        val home: MutableState<TownUiState> = mutableStateOf(contentOf(townOf()))
        val opened: MutableState<TownBuildingKind?> = mutableStateOf(null)
        composeRule.setContent { MyGameTheme { Screen(home.value, opened.value) } }

        val lines: Set<String> = TipKind.entries.map { tip: TipKind ->
            home.value = contentOf(townOf(tip = tip))
            opened.value = tipPageOf(tip)
            composeRule.waitForIdle()
            composeRule.onAllNodesWithText("CONSEJO").assertCountEquals(1)
            tipLineOf(tip)
        }.toSet()

        assertEquals(TipKind.entries.size, lines.size)
    }

    @Test
    fun `shows the waiting list tip on the school's page with no work in hand`() {
        show(townOf(tip = TipKind.WaitingList), place = TownBuildingKind.School)

        composeRule.onNodeWithText("Cerrar el consejo").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `closes the tip it shows`() {
        show(townOf(tip = TipKind.Jobs), place = TownBuildingKind.Office)

        composeRule.onNodeWithText("Cerrar el consejo").performScrollTo().performClick()

        assertEquals(listOf<TownIntent>(TownIntent.TipClosed(TipKind.Jobs)), intents)
    }

    private fun tipPageOf(tip: TipKind): TownBuildingKind = when (tip) {
        TipKind.People -> TownBuildingKind.Homes
        TipKind.Seasons, TipKind.FullStore -> TownBuildingKind.Storage
        TipKind.Office, TipKind.Jobs -> TownBuildingKind.Office
        TipKind.WaitingList -> TownBuildingKind.School
    }

    private fun tipLineOf(tip: TipKind): String {
        val line: String = when (tip) {
            TipKind.People -> "Las obras necesitan gente libre. Construye los hogares para tener más gente."
            TipKind.Seasons -> "En primavera, verano, otoño e invierno, tu pueblo puede ganar más o menos."
            TipKind.WaitingList ->
                "Mientras haya una obra en marcha, otras obras pueden esperar en la lista de espera. " +
                    "Empiezan cuando esa obra esté lista."
            TipKind.Office -> "En la oficina puedes contratar trabajadores y camiones. Envíalos a trabajos en el mapa."
            TipKind.Jobs ->
                "Tus trabajadores y camiones están libres. Envía un equipo a un trabajo en el mapa a cambio de un pago."
            TipKind.FullStore ->
                "Cuando el dinero, la comida, la energía o el material están llenos, tu pueblo no gana más. " +
                    "Construye el almacén para guardar más."
        }
        composeRule.onNodeWithText(line).assertExists()
        return line
    }

    private fun contentOf(town: TownSnapshot): TownUiState.Content = town.contentAt(
        now = readInstant,
        gap = Duration.ZERO,
        requests = TownRequests.none,
        registered = TownRegistered.nothing,
        hiringEntries = emptyMap(),
        closedTips = emptySet(),
    )

    private fun show(town: TownSnapshot, place: TownBuildingKind) {
        composeRule.setContent { MyGameTheme { Screen(contentOf(town), place) } }
    }

    @Composable
    private fun Screen(state: TownUiState, place: TownBuildingKind?) {
        TownScreen(
            place = place,
            onPlaceOpen = {},
            onNewsOpen = {},
            state = state,
            onIntent = { intent: TownIntent -> intents += intent },
            onSchoolOpen = {},
            onMapOpen = {},
        )
    }
}
