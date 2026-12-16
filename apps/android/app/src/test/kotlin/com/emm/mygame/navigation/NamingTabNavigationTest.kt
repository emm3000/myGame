package com.emm.mygame.navigation

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.emm.mygame.Destination
import com.emm.mygame.core.model.town.TownFoundResult
import com.emm.mygame.core.model.town.TownReadResult
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NamingTabNavigationTest : AppNavigationFixture() {

    @Test
    fun `with no town, the Town tab shows the naming with the bar`() {
        onTheNaming()

        tab("Pueblo").assertExists()
    }

    @Test
    fun `system back on the naming shows Today`() {
        onTheNaming()

        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        waitForLine(NOTHING_DUE)
    }

    @Test
    fun `a learner who names no town reaches every other tab from the naming`() {
        onTheNaming()
        repeat(READS_AVAILABLE) { towns.answerRead(TownReadResult.NoTown) }

        otherTabs.forEach { label: String ->
            tab(label).performClick()
            composeRule.waitForIdle()
            composeRule.onAllNodes(hasText(NAMING_TITLE)).assertCountEquals(0)
            tab("Pueblo").performClick()
            waitForLine(NAMING_TITLE)
        }
    }

    @Test
    fun `a town named on its tab opens the town`() {
        onTheNaming()
        towns.answerFound(TownFoundResult.Founded(playedTown()))

        composeRule.onNode(hasSetTextAction()).performScrollTo().performTextInput("Riverton")
        composeRule.onNode(hasText(FOUND_THE_TOWN) and hasClickAction()).performScrollTo().performClick()

        waitForLine(TOWN_HEADER)
    }

    @Test
    fun `a map with no town shows the naming on the Town tab`() {
        showingStack(Destination.Today, Destination.Settings, Destination.Map, townRead = TownReadResult.NoTown)

        waitForLine(NAMING_TITLE)

        tab("Pueblo").assertExists()
    }

    private fun onTheNaming() {
        signedInReading(TownReadResult.NoTown)
        tab("Pueblo").performClick()
        waitForLine(NAMING_TITLE)
    }

    private companion object {
        const val NOTHING_DUE: String = "No tienes repasos pendientes ahora."
        const val FOUND_THE_TOWN: String = "Empezar"
        val otherTabs: List<String> = listOf("Hoy", "Aprender", "Yo")
    }
}
