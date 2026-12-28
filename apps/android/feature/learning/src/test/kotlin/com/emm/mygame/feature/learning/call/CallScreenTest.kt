package com.emm.mygame.feature.learning.call

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.call.CallRefusal
import com.emm.mygame.core.testing.threeCallPhrases
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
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
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
class CallScreenTest {

    @get:Rule
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    private val intents: MutableList<CallIntent> = mutableListOf()

    private var serverNow: Instant? = Instant.parse("2026-12-28T05:30:00Z")

    private var closeCount: Int = 0

    private val offered: CallUiState.Offered = CallUiState.Offered(threeCallPhrases(), isAnswering = false)

    private val answerButton: SemanticsMatcher = hasText("Contestar") and hasClickAction()

    private val phoneZone: TimeZone = TimeZone.getDefault()

    @Before
    fun putThePhoneInLima() {
        TimeZone.setDefault(TimeZone.getTimeZone("America/Lima"))
    }

    @After
    fun returnThePhone() {
        TimeZone.setDefault(phoneZone)
    }

    @Test
    fun `the page holds the situation, the phrases with their meanings and the whole notice above Answer`() {
        draw(offered)

        assertEquals(
            listOf(
                "Dana te está llamando",
                "El cliente adelantó la demo para hoy a las 3. No está lista y tú no estás en la oficina.",
                "Intenta usar estas:",
                "find out",
                "averiguar",
                "come up",
                "idear",
                "turn out",
                "resultar",
                "Dana es un modelo, no una persona, y puede equivocarse. Esta app no envía tu voz a ningún lado. " +
                    "Si dictas con tu teclado, el teclado sí puede enviarla. Lo que dices o escribes va como texto " +
                    "a Groq, una empresa de Estados Unidos que no lo guarda. No cuentes nada privado.",
                "Contestar",
                "Ahora no",
            ),
            linesInOrder(),
        )
    }

    @Test
    fun `Answer answers the call`() {
        draw(offered)

        composeRule.onNode(answerButton).performScrollTo().performClick()

        assertEquals(listOf<CallIntent>(CallIntent.AnswerTapped), intents)
    }

    @Test
    fun `Answer waits while the call is being stored`() {
        draw(offered.copy(isAnswering = true))

        composeRule.onNode(answerButton).assertIsNotEnabled()
    }

    @Test
    fun `Not now and the close button leave the page`() {
        draw(offered)

        composeRule.onNode(hasText("Ahora no")).performScrollTo().performClick()
        composeRule.onNode(hasContentDescription("Cerrar")).performClick()

        assertEquals(2 to emptyList<CallIntent>(), closeCount to intents)
    }

    @Test
    fun `fewer than three phrases says so and offers no Answer`() {
        draw(CallUiState.Refused(CallRefusal.TooFewPhrases))

        assertEquals(
            listOf("Dana necesita tres frases que ya hayas estudiado. Sigue con tus lecciones."),
            linesInOrder(),
        )
    }

    @Test
    fun `a spent budget says when the next call opens, in the phone's time`() {
        draw(spentUntil("2026-12-28T23:30:00Z"))

        assertEquals(
            listOf("No hay más llamadas por ahora. La próxima se abre a las 18:30."),
            linesInOrder(),
        )
    }

    @Test
    fun `a spent budget says a la before an opening at hour 1`() {
        draw(spentUntil("2026-12-28T06:05:00Z"))

        assertEquals(
            listOf("No hay más llamadas por ahora. La próxima se abre a la 01:05."),
            linesInOrder(),
        )
    }

    @Test
    fun `a spent budget names tomorrow when the next call opens on the next day`() {
        serverNow = Instant.parse("2026-12-28T00:27:00Z")

        draw(spentUntil("2026-12-28T20:28:00Z"))

        assertEquals(
            listOf("No hay más llamadas por ahora. La próxima se abre mañana a las 15:28."),
            linesInOrder(),
        )
    }

    @Test
    fun `a spent budget names tomorrow in English too`() {
        serverNow = Instant.parse("2026-12-28T00:27:00Z")

        draw(spentUntil("2026-12-28T20:28:00Z"), CopyLanguage(ScaffoldLanguage.None, ChromePhase.English))

        assertEquals(
            listOf("No more calls for now. The next one opens tomorrow at 3:28\u202FPM."),
            linesInOrder(),
        )
    }

    @Test
    fun `a spent budget drops the day when the server's time is not known`() {
        serverNow = null

        draw(spentUntil("2026-12-28T20:28:00Z"))

        assertEquals(
            listOf("No hay más llamadas por ahora. La próxima se abre a las 15:28."),
            linesInOrder(),
        )
    }

    @Test
    fun `a screen reader hears the title as a heading`() {
        draw(offered)

        composeRule.onNode(isHeading()).assert(hasText("Dana te está llamando"))
    }

    @Test
    fun `a screen reader hears each phrase together with its meaning`() {
        draw(offered)

        assertEquals(
            listOf(true, true, true),
            offered.phrases.map { phrase ->
                composeRule.onAllNodes(hasText(phrase.text) and hasText(phrase.meaning)).fetchSemanticsNodes().size == 1
            },
        )
    }

    @Test
    fun `a spent budget reads in English for a learner with no help language`() {
        draw(spentUntil("2026-12-28T23:30:00Z"), CopyLanguage(ScaffoldLanguage.None, ChromePhase.English))

        assertEquals(
            listOf("No more calls for now. The next one opens at 6:30\u202FPM."),
            linesInOrder(),
        )
    }

    @Test
    fun `a failed read offers the retry and no Answer`() {
        draw(CallUiState.Unreachable)

        composeRule.onNode(hasText("Volver a intentarlo")).performClick()

        assertEquals(
            listOf(
                "No hemos podido hablar con el servidor. Vuelve a intentarlo en un momento.",
                "Volver a intentarlo",
            ),
            linesInOrder(),
        )
        assertEquals(listOf<CallIntent>(CallIntent.RetryTapped), intents)
    }

    @Test
    fun `the page loads with no words and a way out`() {
        composeRule.mainClock.autoAdvance = false
        draw(CallUiState.Loading)
        composeRule.mainClock.advanceTimeBy(PAST_THE_REVEAL_MILLIS)

        assertEquals(emptyList<String>(), linesInOrder())
        composeRule.onNode(hasContentDescription("Cerrar")).assertExists()
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `Answer can be reached at the largest font size`() {
        draw(offered)

        val answer: SemanticsNodeInteraction = composeRule.onNode(answerButton).performScrollTo()

        assertTrue("Answer is out of sight", answer.isDisplayed())
    }

    private fun spentUntil(nextAt: String): CallUiState =
        CallUiState.Refused(CallRefusal.BudgetSpent(Instant.parse(nextAt)))

    private fun linesInOrder(): List<String> = composeRule
        .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
        .fetchSemanticsNodes()
        .flatMap { node -> node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { line -> line.text } }

    private fun draw(
        state: CallUiState,
        language: CopyLanguage = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Scaffold),
    ) {
        composeRule.setContent {
            MyGameTheme {
                ProvideCopyLanguage(language = language) {
                    CallScreen(
                        state = state,
                        serverNow = { serverNow },
                        onIntent = intents::add,
                        onClose = { closeCount += 1 },
                    )
                }
            }
        }
    }

    private companion object {
        const val PAST_THE_REVEAL_MILLIS: Long = 1_000
    }
}
