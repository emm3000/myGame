package com.emm.mygame.feature.learning.call

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.feature.learning.call.CallUiState.Step
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
class CallBrokenScreenTest : CallScreenFixture() {

    private val broken: CallUiState.Ongoing = written.copy(step = Step.Broken(canResend = true))

    @Test
    fun `a broken line shows the reply as it was sent, with Send it again and Hang up`() {
        draw(broken)

        assertEquals(
            listOf("Tu respuesta", BROKE_UP, "Enviar otra vez", "Colgar"),
            linesInOrder().takeLast(4),
        )
        composeRule.onNode(hasText("My car broke down.")).assertExists()
        composeRule.onNode(hasSetTextAction()).assertDoesNotExist()
    }

    @Test
    fun `Send it again says so`() {
        draw(broken)

        tap("Enviar otra vez")

        assertEquals(listOf<CallIntent>(CallIntent.SendAgainTapped), intents)
    }

    @Test
    fun `with no resend left only Hang up is left beside the reply`() {
        draw(written.copy(step = Step.Broken(canResend = false)))

        assertEquals(listOf("Tu respuesta", BROKE_UP, "Colgar"), linesInOrder().takeLast(3))
        composeRule.onNode(hasText("My car broke down.")).assertExists()
    }

    @Test
    fun `a screen reader is told that the line broke, politely`() {
        draw(broken)

        val region: LiveRegionMode =
            composeRule.onNode(hasText(BROKE_UP)).fetchSemanticsNode().config[SemanticsProperties.LiveRegion]

        assertEquals(LiveRegionMode.Polite, region)
    }

    @Test
    fun `a reply Dana cannot read says why and stays open to change`() {
        draw(written.copy(step = Step.Unreadable))

        assertEquals(
            listOf(
                "Dana no puede leer eso. Escríbelo en inglés, en 300 caracteres o menos.",
                "Empezar de nuevo",
                "Enviar",
                "Colgar",
            ),
            linesInOrder().takeLast(4),
        )
        composeRule.onNode(field).assertExists()
    }

    @Test
    fun `a budget spent in the middle says when the next call opens, beside the reply`() {
        draw(written.copy(step = Step.BudgetSpent(nextAt = Instant.parse("2026-12-29T09:00:00Z"))))

        composeRule.onNode(hasText("No hay más llamadas por ahora", substring = true)).assertExists()
        composeRule.onNode(hasText("My car broke down.")).assertExists()
        assertEquals("Colgar", linesInOrder().last())
    }

    @Test
    fun `a line that waits offers Listen above the reply`() {
        draw(replying.copy(isLineUnheard = true))

        tap("Escuchar")

        assertEquals(listOf<CallIntent>(CallIntent.ListenTapped), intents)
        composeRule.onNode(field).assertExists()
    }

    @Test
    fun `a goodbye that waits offers Listen and Hang up alone`() {
        draw(replying.copy(step = Step.Over, isLineUnheard = true))

        composeRule.onNode(hasText("Escuchar") and hasClickAction()).assertExists()
        composeRule.onNode(field).assertDoesNotExist()
        assertEquals("Colgar", linesInOrder().last())
    }

    @Test
    fun `Start over and Hang up are apart, with Send between them`() {
        draw(written)

        assertEquals(listOf("Empezar de nuevo", "Enviar", "Colgar"), linesInOrder().takeLast(3))
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `at the largest font size the broken line is in sight and Send it again can be reached`() {
        draw(written.copy(step = Step.Waiting))

        composeRule.runOnIdle { drawn = broken }
        composeRule.waitForIdle()

        assertTrue("the failure is out of sight", composeRule.onNode(hasText(BROKE_UP)).isDisplayed())
        assertTrue(composeRule.onNode(hasText("Enviar otra vez")).performScrollTo().isDisplayed())
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `at the largest font size the line of a spent budget comes into sight`() {
        val answered: CallUiState.Ongoing = written.copy(line = LONG_LINE)
        draw(answered.copy(step = Step.Waiting))

        composeRule.runOnIdle {
            drawn = answered.copy(step = Step.BudgetSpent(nextAt = Instant.parse("2026-12-29T09:00:00Z")))
        }
        composeRule.waitForIdle()

        assertTrue(
            "the refusal is out of sight",
            composeRule.onNode(hasText("No hay más llamadas por ahora", substring = true)).isDisplayed(),
        )
    }

    private companion object {
        const val LONG_LINE: String =
            "Finally! The client moved the demo to three o'clock today, and you're not at your desk. What happened?"
        const val BROKE_UP: String = "Se cortó la línea. Lo que dijiste sigue aquí."
    }
}
