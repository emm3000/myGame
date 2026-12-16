package com.emm.mygame.feature.town

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.unit.DpRect
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.town.TownFoundRefusal
import com.emm.mygame.core.model.town.TownRegistered
import com.emm.mygame.core.model.town.TownResourceKind
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.model.town.building.TownBuildingKind
import com.emm.mygame.core.model.town.building.TownWorkRefusal
import com.emm.mygame.core.projection.town.building.BlockReason
import com.emm.mygame.core.projection.town.building.StartStatus
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import com.emm.mygame.feature.town.building.PlaceCard
import com.emm.mygame.feature.town.building.work.SlotLine
import com.emm.mygame.feature.town.building.work.StopStatus
import com.emm.mygame.feature.town.building.work.WorkTarget
import com.emm.mygame.feature.town.naming.NamingStatus
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.TimeZone
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en")
class TownLanguageTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val spanishPhase: CopyLanguage = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Scaffold)

    private val bothPhase: CopyLanguage = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Both)

    private val englishPhase: CopyLanguage = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.English)

    private val noScaffold: CopyLanguage = CopyLanguage(ScaffoldLanguage.None, ChromePhase.English)

    private val farmShortOfMoneyAndFood: TownSnapshot.Building = TownSnapshot.Building(
        TownBuildingKind.Farm,
        level = 1,
        next = nextLevelOf(
            costs = listOf(
                TownSnapshot.Cost(TownResourceKind.Money, 400),
                TownSnapshot.Cost(TownResourceKind.Food, 300),
            ),
        ),
    )

    private val home: TownUiState.Content = townOf(places = placesOf(farmShortOfMoneyAndFood)).readContent()

    private val farmShortOfMoneyFoodAndPower: TownSnapshot.Building = farmShortOfMoneyAndFood.copy(
        next = nextLevelOf(
            costs = listOf(
                TownSnapshot.Cost(TownResourceKind.Money, 400),
                TownSnapshot.Cost(TownResourceKind.Food, 300),
                TownSnapshot.Cost(TownResourceKind.Power, 900_000),
            ),
        ),
    )

    private val homeShortOfThree: TownUiState.Content =
        townOf(places = placesOf(farmShortOfMoneyFoodAndPower)).readContent()

    private val homeBuildingForThreeDays: TownUiState.Content =
        townOf(slot = workOf(TownBuildingKind.Farm, lasting = 3.days)).readContent()

    private val farmAtLevelTwo: WorkTarget = WorkTarget(TownBuildingKind.Farm, level = 2)

    private val busyFarm: SlotLine.Busy = SlotLine.Busy(
        building = TownBuildingKind.Farm,
        level = 2,
        remaining = 5.minutes,
        total = 10.minutes,
        finishesAt = readInstant + 5.minutes,
    )

    private val homeBuildingTheFarm: TownUiState.Content = home.copy(slot = busyFarm)

    private val listFull: BlockReason = BlockReason.WaitingListFull(cap = 2)

    private val blankNameRefused: TownUiState.Naming =
        TownUiState.Naming(name = "", status = NamingStatus.Refused(TownFoundRefusal.BlankTownName))

    private val phoneZone: TimeZone = TimeZone.getDefault()

    @Before
    fun drawInUtc() {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    }

    @After
    fun restorePhoneZone() {
        TimeZone.setDefault(phoneZone)
    }

    private fun show(language: CopyLanguage, state: TownUiState = home, place: TownBuildingKind? = null) {
        composeRule.setContent {
            ProvideCopyLanguage(language = language) {
                MyGameTheme {
                    TownScreen(
                        place = place,
                        onPlaceOpen = {},
                        onNewsOpen = {},
                        state = state,
                        onIntent = {},
                        onSchoolOpen = {},
                    )
                }
            }
        }
    }

    private fun assertDrawn(vararg lines: String) {
        lines.forEach { line: String -> composeRule.onAllNodesWithText(line).onFirst().assertExists() }
    }

    private fun assertNotDrawn(vararg lines: String) {
        lines.forEach { line: String -> composeRule.onAllNodesWithText(line).assertCountEquals(0) }
    }

    private fun lineOf(text: String): DpRect =
        composeRule.onAllNodesWithText(text, useUnmergedTree = true).onFirst().getUnclippedBoundsInRoot()

    private fun assertEnglishOverSpanish(english: String, spanish: String) {
        assertTrue("$english over $spanish", lineOf(english).bottom <= lineOf(spanish).top)
    }

    @Test
    fun `draws the town home in Spanish in the Spanish phase`() {
        show(spanishPhase)

        assertDrawn("Riverton · Pueblo", "Noticias del pueblo", "Granja")
        assertDrawn("Necesitas 300 de dinero y 200 de comida más.")
        assertNotDrawn("Riverton · Town", "Town News", "Farm")
    }

    @Test
    fun `draws English over Spanish in the both phase`() {
        show(bothPhase)

        assertEnglishOverSpanish("Riverton · Town", "Riverton · Pueblo")
        assertEnglishOverSpanish("Town News", "Noticias del pueblo")
        assertEnglishOverSpanish("Farm", "Granja")
    }

    @Test
    fun `draws a composed line English over Spanish in the both phase`() {
        show(bothPhase, place = TownBuildingKind.Farm)

        assertEnglishOverSpanish(
            english = "You need 300 money and 200 food more.",
            spanish = "Necesitas 300 de dinero y 200 de comida más.",
        )
    }

    @Test
    fun `draws the town home in English in the English phase`() {
        show(englishPhase)

        assertDrawn("Riverton · Town", "Town News", "Farm")
        assertDrawn("You need 300 money and 200 food more.")
        assertNotDrawn("Riverton · Pueblo", "Noticias del pueblo", "Granja")
    }

    @Test
    fun `writes a later finish day the English way in the English phase`() {
        show(englishPhase, homeBuildingForThreeDays, place = TownBuildingKind.Farm)

        composeRule.onNode(hasText("Nov 8", substring = true)).assertExists()
    }

    @Test
    fun `writes a later finish time on the American clock in the English phase`() {
        show(englishPhase, homeBuildingForThreeDays, place = TownBuildingKind.Farm)

        composeRule.onNode(hasText("Nov 8 10:00\u202FAM", substring = true)).assertExists()
    }

    @Test
    fun `joins three shortfalls with a serial comma in the English phase`() {
        show(englishPhase, homeShortOfThree, place = TownBuildingKind.Farm)

        composeRule.onNode(hasText("You need 300 money, 200 food, and ", substring = true)).assertExists()
    }

    @Test
    fun `joins three shortfalls with no comma before y in the Spanish phase`() {
        show(spanishPhase, homeShortOfThree, place = TownBuildingKind.Farm)

        composeRule.onNode(hasText("Necesitas 300 de dinero, 200 de comida y ", substring = true)).assertExists()
    }

    @Test
    fun `draws the town home in English under none`() {
        show(noScaffold)

        assertDrawn("Riverton · Town", "Town News", "Farm")
        assertDrawn("You need 300 money and 200 food more.")
        assertNotDrawn("Riverton · Pueblo", "Noticias del pueblo", "Granja")
    }

    @Test
    fun `draws naming in Spanish in the Spanish phase`() {
        show(spanishPhase, blankNameRefused)

        assertDrawn("Ponle nombre a tu pueblo", "Ahora diriges tu propio pueblo.", "Nombre del pueblo", "Empezar")
        assertNotDrawn("Name your town", "You are the mayor.", "Town name", "Start")
    }

    @Test
    fun `draws naming English over Spanish in the both phase`() {
        show(bothPhase, blankNameRefused)

        assertEnglishOverSpanish("Name your town", "Ponle nombre a tu pueblo")
        assertEnglishOverSpanish("You are the mayor.", "Ahora diriges tu propio pueblo.")
        assertEnglishOverSpanish("Start", "Empezar")
    }

    @Test
    fun `draws naming in English under none`() {
        show(noScaffold, blankNameRefused)

        assertDrawn("Name your town", "You are the mayor.", "Town name", "Start", "Write a name for your town.")
        assertNotDrawn("Ponle nombre a tu pueblo", "Empezar", "Escribe un nombre para tu pueblo.")
    }

    @Test
    fun `draws the fixed copy in Spanish for an es player in the English phase`() {
        show(englishPhase, blankNameRefused)

        assertDrawn("Name your town", "Start", "Escribe un nombre para tu pueblo.")
        assertNotDrawn("Write a name for your town.")
    }

    @Test
    fun `draws the fixed copy in Spanish alone in the both phase`() {
        show(bothPhase, TownUiState.Failed)

        assertDrawn("No hemos podido hablar con el servidor. Vuelve a intentarlo en un momento.")
        assertNotDrawn("We could not reach the server. Try again in a moment.")
    }

    @Test
    fun `draws the retry English over Spanish in the both phase`() {
        show(bothPhase, TownUiState.Failed)

        assertEnglishOverSpanish("Try again", "Volver a intentarlo")
    }

    @Test
    fun `draws a refused stop of building work in Spanish for an es player in the English phase`() {
        val refused: TownUiState.Content = homeBuildingTheFarm.copy(
            stop = StopStatus.Refused(farmAtLevelTwo, TownWorkRefusal.BuildingWorkNotFound(level = 2)),
        )

        show(englishPhase, refused, place = TownBuildingKind.Farm)

        assertDrawn("La obra del nivel 2 ya no está en la lista. Quizá ya terminó.")
        assertNotDrawn("The work for level 2 is no longer on the list. It may have finished.")
    }

    @Test
    fun `draws a full waiting list in Spanish for an es player in the English phase`() {
        val full: TownUiState.Content = home.copy(
            places = home.places.map { place: PlaceCard ->
                if (place.kind == TownBuildingKind.Farm) place.copy(block = listFull) else place
            },
        )

        show(englishPhase, full, place = TownBuildingKind.Farm)

        assertDrawn("La lista de espera ya tiene 2 obras. Espera a que termine alguna.")
        assertNotDrawn("The waiting list already holds 2 works. Wait for one to finish.")
    }

    @Test
    fun `draws every unreachable answer in Spanish for an es player in the English phase`() {
        val unreachable: TownUiState.Content = homeBuildingTheFarm.copy(
            start = StartStatus.Unreachable(TownBuildingKind.Farm),
            stop = StopStatus.Unreachable(farmAtLevelTwo),
        )

        show(englishPhase, unreachable, place = TownBuildingKind.Farm)

        assertEquals(2, unreachableLines())
        assertNotDrawn("We could not reach the server. Try again in a moment.")
    }

    @Test
    fun `draws a refused start in Spanish for an es player in the English phase`() {
        val refused: TownUiState.Content = home.copy(
            start = StartStatus.Refused(TownBuildingKind.Farm, TownWorkRefusal.TopLevelReached(level = 5)),
        )

        show(englishPhase, refused, place = TownBuildingKind.Farm)

        assertDrawn("Farm", "Este edificio ya está en su nivel más alto, el 5.")
        assertNotDrawn("This building is already at its top level, 5.")
    }

    private fun unreachableLines(): Int =
        composeRule.onAllNodesWithText(UNREACHABLE_IN_SPANISH, useUnmergedTree = true).fetchSemanticsNodes().size

    private companion object {
        const val UNREACHABLE_IN_SPANISH: String =
            "No hemos podido hablar con el servidor. Vuelve a intentarlo en un momento."
    }

    private fun TownSnapshot.readContent(): TownUiState.Content = contentAt(
        now = readInstant,
        gap = Duration.ZERO,
        requests = TownRequests.none,
        registered = TownRegistered.nothing,
    )
}
