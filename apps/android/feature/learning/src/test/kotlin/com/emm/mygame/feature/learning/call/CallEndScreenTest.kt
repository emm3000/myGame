package com.emm.mygame.feature.learning.call

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.testing.threeCallPhrases
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class CallEndScreenTest : CallScreenFixture() {

    private val ended: CallUiState.Ended =
        CallUiState.Ended(threeCallPhrases(), saidWords = setOf(threeCallPhrases()[1].word))

    @Test
    fun `the end shows the count, the three phrases, the line that nobody checked and Done, and nothing else`() {
        draw(ended)

        assertEquals(
            listOf(
                "Dijiste 1 de 3",
                "find out",
                "come up",
                "turn out",
                "Aquí nadie revisó tu inglés.",
                "Listo",
            ),
            linesInOrder(),
        )
    }

    @Test
    fun `the end says which phrases were said and which not yet`() {
        draw(ended)

        listOf("find out, todavía no", "come up, dicha", "turn out, todavía no").forEach { spoken: String ->
            composeRule.onNode(hasContentDescription(spoken)).assertExists()
        }
    }

    @Test
    fun `the end counts none and all`() {
        draw(ended.copy(saidWords = emptySet()))
        composeRule.onNode(hasText("Dijiste 0 de 3") and isHeading()).assertExists()

        composeRule.runOnIdle { drawn = ended.copy(saidWords = threeCallPhrases().map { it.word }.toSet()) }

        composeRule.onNode(hasText("Dijiste 3 de 3") and isHeading()).assertExists()
    }

    @Test
    fun `Done and the close button leave the end`() {
        draw(ended)

        tap("Listo")
        composeRule.onNode(hasContentDescription("Cerrar")).performClick()

        assertEquals(2 to emptyList<CallIntent>(), closeCount to intents)
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `Done can be reached at the largest font size`() {
        draw(ended)

        assertTrue("Done is out of sight", composeRule.onNode(hasText("Listo")).performScrollTo().isDisplayed())
    }
}
