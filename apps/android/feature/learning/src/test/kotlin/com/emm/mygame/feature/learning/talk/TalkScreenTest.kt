package com.emm.mygame.feature.learning.talk

import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.talk.TalkPlace
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import com.emm.mygame.core.ui.voice.VoiceControlsState.Recorder
import com.emm.mygame.feature.learning.talk.TalkUiState.LostTake
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@RunWith(RobolectricTestRunner::class)
class TalkScreenTest {

    @get:Rule
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    private val intents: MutableList<TalkIntent> = mutableListOf()

    private val ready: TalkUiState.Taking = TalkUiState.Taking(
        task = TalkTask.DailyUpdate,
        keptLengths = emptyList(),
        recorder = Recorder.Ready,
        lost = null,
        isAskingToLeave = false,
        isPickingTask = false,
        last = null,
    )

    private val ended: TalkUiState.Ended = TalkUiState.Ended(
        task = TalkTask.DailyUpdate,
        firstLength = 58.seconds,
        lastLength = 30.seconds,
        asked = null,
        isSounding = false,
        isAskingToDelete = false,
    )

    private val questions: List<String> =
        listOf("¿Qué terminaste ayer?", "¿En qué trabajas hoy?", "¿Tienes algún bloqueo?")

    private val opening: List<String> = listOf("Empieza así:", "Yesterday I worked on…", "Ayer trabajé en…")

    @Test
    fun `before take 1 the page holds the situation, the questions, the opening line, the help and the link`() {
        draw(ready)

        assertEquals(
            listOf("Tu daily", "Tu equipo está en la llamada y te toca hablar.", "Habla de esto:") + questions +
                opening + listOf(
                    "Si te quedas en blanco, lee la siguiente pregunta y respóndela.",
                    "¿Te falta una palabra? Dila en español y sigue.",
                    "No se envía nada. Se queda en este teléfono.",
                    "Hablar de otra cosa",
                    "Toma 1 de 3. Tienes 60 segundos.",
                    "Grabar",
                ),
            linesInOrder(),
        )
    }

    @Test
    fun `take 1 keeps the task, its questions and the opening line`() {
        draw(ready.copy(recorder = Recorder.Recording(left = 42.seconds)))

        assertEquals(
            listOf("Tu daily") + questions + opening + listOf("Toma 1 de 3. Tienes 60 segundos.", "Detener"),
            linesInOrder().map { line: String -> line.substringBefore(" 0:") }.filterNot("0:42"::equals),
        )
    }

    @Test
    fun `take 2 keeps the questions and loses the opening line`() {
        draw(ready.copy(keptLengths = listOf(58.seconds)))

        assertEquals(
            listOf("Tu daily", "Di lo mismo otra vez. Puedes usar las mismas palabras.") + questions +
                listOf("Toma 2 de 3. Tienes 45 segundos.", "Grabar"),
            linesInOrder(),
        )
    }

    @Test
    fun `take 3 leaves the task alone`() {
        draw(ready.copy(keptLengths = listOf(58.seconds, 45.seconds)))

        assertEquals(
            listOf(
                "Tu daily",
                "Una última vez, sin nada que leer.",
                "Toma 3 de 3. Tienes 30 segundos.",
                "Grabar",
            ),
            linesInOrder(),
        )
    }

    @Test
    fun `the opening line is in English with no meaning for a learner with no help language`() {
        draw(ready, CopyLanguage(ScaffoldLanguage.None, ChromePhase.English))

        assertEquals(1, linesInOrder().count("Yesterday I worked on…"::equals))
        composeRule.onNode(hasText("Your daily update")).assertExists()
    }

    @Test
    fun `every task draws its own copy`() {
        var task: TalkTask by mutableStateOf(TalkTask.DailyUpdate)
        composeRule.setContent { InLanguage { TalkScreen(state = ready.copy(task = task), onIntent = {}) } }

        val titles: List<String> = TalkTask.entries.map { shown: TalkTask ->
            composeRule.runOnIdle { task = shown }
            linesInOrder().first()
        }

        assertEquals(
            listOf(
                "Tu daily",
                "Un bug en el que trabajas",
                "Pedir ayuda",
                "Un cambio que hiciste",
                "Háblame de ti",
                "Un problema difícil que resolviste",
            ),
            titles,
        )
    }

    @Test
    fun `Record starts a take, and the same button stops it`() {
        var state: TalkUiState by mutableStateOf(ready)
        composeRule.setContent { InLanguage { TalkScreen(state = state, onIntent = intents::add) } }
        composeRule.onNode(hasText("Grabar") and hasClickAction()).performClick()
        composeRule.runOnIdle { state = ready.copy(recorder = Recorder.Recording(left = 42.seconds)) }

        composeRule.onNode(hasText("Detener") and hasClickAction()).performClick()

        assertEquals(listOf(TalkIntent.RecordTapped, TalkIntent.StopTapped), intents)
    }

    @Test
    fun `a take too short says so on the same step`() {
        draw(ready.copy(lost = LostTake.TooShort))

        composeRule.onNode(hasText("Duró menos de 10 segundos. Cuenta un poco más.")).assertExists()
    }

    @Test
    fun `a cut take says so on the same step`() {
        draw(ready.copy(keptLengths = listOf(58.seconds), lost = LostTake.Cut))

        composeRule.onNode(hasText("La toma se cortó y no se guardó. Dila otra vez.")).assertExists()
        composeRule.onNode(hasText("Toma 2 de 3. Tienes 45 segundos.")).assertExists()
    }

    @Test
    fun `a busy microphone says that a call or another app has it`() {
        draw(ready.copy(lost = LostTake.MicrophoneBusy))

        composeRule
            .onNode(hasText("Una llamada u otra app está usando el micrófono. Inténtalo cuando quede libre."))
            .assertExists()
    }

    @Test
    fun `a phone with no room says so`() {
        draw(ready.copy(lost = LostTake.NoRoom))

        composeRule
            .onNode(hasText("No hay espacio en tu teléfono para grabar. Libera espacio e inténtalo de nuevo."))
            .assertExists()
    }

    @Test
    fun `a denied microphone links to the phone's settings`() {
        draw(ready.copy(recorder = Recorder.Denied))

        composeRule.onNode(hasText("Abrir los ajustes") and hasClickAction()).performClick()

        assertEquals(listOf<TalkIntent>(TalkIntent.RecordSettingsTapped), intents)
    }

    @Test
    fun `the question to leave stands in place, with a way out and a way to stay`() {
        draw(ready.copy(keptLengths = listOf(58.seconds), isAskingToLeave = true))

        composeRule.onNode(hasText("¿Salir? Se borrará lo que grabaste.")).assertExists()
        composeRule.onNode(hasText("Quedarme") and hasClickAction()).performClick()
        composeRule.onNode(hasText("Salir") and hasClickAction()).performClick()

        assertEquals(listOf(TalkIntent.StayTapped, TalkIntent.LeaveTapped), intents)
    }

    @Test
    fun `the close button is named`() {
        draw(ready)

        composeRule.onNode(hasContentDescription("Cerrar")).performClick()

        assertEquals(listOf<TalkIntent>(TalkIntent.CloseTapped), intents)
    }

    @Test
    fun `the end plays each take, each with its length, and says nothing of the voice`() {
        draw(ended)

        assertEquals(
            listOf(
                "Escucha las dos",
                "¿Dónde te detuviste a buscar una palabra en la primera? ¿Y en la última?",
                "Escuchar la primera, 0:58",
                "Escuchar la última, 0:30",
                "Al repetir suele sonar más fluido. Aquí nadie revisa tu inglés.",
                "Estas dos se quedan en este teléfono hasta que termines esta charla otra vez, " +
                    "las borres o salgas de tu cuenta.",
                "Listo",
                "Borrar las dos",
            ),
            linesInOrder(),
        )
    }

    @Test
    fun `a take's length never reads longer than the take was`() {
        draw(ended.copy(firstLength = 58_900.milliseconds, lastLength = 30_040.milliseconds))

        composeRule.onNode(hasText("Escuchar la primera, 0:58")).assertExists()
        composeRule.onNode(hasText("Escuchar la última, 0:30")).assertExists()
    }

    @Test
    fun `the end's buttons play and leave`() {
        draw(ended)

        listOf("Escuchar la primera, 0:58", "Escuchar la última, 0:30", "Listo").forEach { label: String ->
            composeRule.onNode(hasText(label) and hasClickAction()).performScrollTo().performClick()
        }

        assertEquals(
            listOf(
                TalkIntent.PlayTapped(TalkPlace.First),
                TalkIntent.PlayTapped(TalkPlace.Last),
                TalkIntent.DoneTapped,
            ),
            intents,
        )
    }

    @Test
    fun `the phone's screen stays on only while a take records`() {
        var state: TalkUiState by mutableStateOf(ready)
        var view: View? = null
        composeRule.setContent {
            view = LocalView.current
            InLanguage { TalkScreen(state = state, onIntent = {}) }
        }

        val isKeptOn: List<Boolean?> = listOf(
            ready,
            ready.copy(recorder = Recorder.Recording(left = 42.seconds)),
            ready.copy(keptLengths = listOf(58.seconds)),
            ended,
        ).map { drawn: TalkUiState ->
            composeRule.runOnIdle { state = drawn }
            composeRule.runOnIdle { view?.keepScreenOn }
        }

        assertEquals(listOf(false, true, false, false), isKeptOn)
    }

    @Test
    fun `Record is in sight as the page opens`() {
        draw(ready)

        assertTrue("Record is out of sight", composeRule.onNode(hasText("Grabar")).isDisplayed())
        assertTrue("the opening line is out of sight", composeRule.onNode(hasText(opening[1])).isDisplayed())
    }

    private fun linesInOrder(): List<String> = composeRule
        .onAllNodes(hasText("", substring = true))
        .fetchSemanticsNodes()
        .filter { node -> node.config.getOrNull(SemanticsProperties.HideFromAccessibility) == null }
        .flatMap { node -> node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { line -> line.text } }

    private fun draw(state: TalkUiState, language: CopyLanguage = inSpanish) {
        composeRule.setContent { InLanguage(language) { TalkScreen(state = state, onIntent = intents::add) } }
    }

    @Composable
    private fun InLanguage(language: CopyLanguage = inSpanish, content: @Composable () -> Unit) {
        MyGameTheme { ProvideCopyLanguage(language = language, content = content) }
    }

    private companion object {
        val inSpanish: CopyLanguage = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Scaffold)
    }
}
