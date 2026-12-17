package com.emm.mygame.navigation

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.Destination
import com.emm.mygame.core.designsystem.navigation.NAVIGATION_BAR
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.core.model.learning.words.LearnerWordsResult
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MeNavigationTest : AppNavigationFixture() {

    private val settingsTitle: SemanticsMatcher = hasText("Ajustes").and(isHeading())

    private val meTitle: SemanticsMatcher = hasText("Yo").and(isHeading())

    private val backToMe: SemanticsMatcher =
        hasText("Yo").and(hasClickAction()).and(!hasAnyAncestor(hasTestTag(NAVIGATION_BAR)))

    private fun openingSettingsFromMe() {
        sessions.answerRestore(verifiedSession)
        sessions.answerRestore(verifiedSession)
        showingStack(Destination.Home, Destination.Me)
        link("Ajustes").performClick()
        waitedFor(settingsTitle)
    }

    @Test
    fun `Settings is one tap from Me and holds the reminder, the help language, the theme and the sign-out`() {
        openingSettingsFromMe()

        listOf("Idioma de ayuda", "Recordatorio de estudio", "Tema", "Salir").forEach { held: String ->
            waitedFor(hasText(held)).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun `Settings keeps the bar, with the Me tab lit`() {
        openingSettingsFromMe()

        tab("Yo").assertIsSelected()
    }

    @Test
    fun `the header of Settings leads back to Me`() {
        openingSettingsFromMe()

        waitedFor(backToMe).performClick()

        waitedFor(meTitle).assertIsDisplayed()
    }

    @Test
    fun `the words are read again on the way back from Settings`() {
        openingSettingsFromMe()
        val readBefore: Int = words.readCount

        waitedFor(backToMe).performClick()
        waitedFor(meTitle)
        composeRule.waitForIdle()

        assertEquals(1 to 2, readBefore to words.readCount)
    }

    @Test
    fun `the way on of a new account opens Home`() {
        words.answerWords(LearnerWordsResult.Read(noWords))
        showingStack(Destination.Home, Destination.Me)

        link("Ir a Inicio").performClick()

        waitedFor(hasText("Inicio").and(isHeading())).assertIsDisplayed()
    }

    private val noWords: LearnerWords = LearnerWords(
        words = emptyList(),
        toWorkOn = emptyList(),
        toWorkOnKeptCount = 0,
        learnedLast = emptyList(),
        keptCounts = LearnerWords.KeptCounts(recall = 0, hold = 0, retained = 0),
    )
}
