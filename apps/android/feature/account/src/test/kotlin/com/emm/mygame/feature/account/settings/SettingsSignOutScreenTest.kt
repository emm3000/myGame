package com.emm.mygame.feature.account.settings

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import com.emm.mygame.core.designsystem.control.WORKING_DOTS
import com.emm.mygame.core.designsystem.theme.MyGameSizes
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.account.PlayerScaffold
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val SIGN_OUT: String = "Salir"
private const val REMINDER_TITLE: String = "Recordatorio de estudio"
private const val HELP_LANGUAGE: String = "Idioma de ayuda"
private const val WAITING: String = "Esperando"
private const val SPANISH: String = "Español"
private const val NONE: String = "Ninguno"
private const val REMINDER_OFFER: String = "Activa un recordatorio de estudio"

@RunWith(RobolectricTestRunner::class)
class SettingsSignOutScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val sentIntents: MutableList<SettingsIntent> = mutableListOf()

    private val loaded: SettingsUiState.Loaded =
        SettingsUiState.Loaded(PlayerScaffold.Spanish, SettingsUiState.Change.Untouched, firstReminder)

    private val offered: SettingsUiState.Loaded = loaded.copy(reminder = firstReminder.copy(isOffered = true))

    private fun draw(state: SettingsUiState) {
        composeRule.setContent {
            MyGameTheme {
                SettingsScreen(state = state, onIntent = { sentIntents += it }, onNotificationSettingsOpen = {})
            }
        }
    }

    private fun radioOf(label: String): SemanticsNodeInteraction =
        composeRule.onNode(hasText(label, substring = true) and isSelectable()).performScrollTo()

    private fun reminderSwitch(): SemanticsNodeInteraction =
        composeRule.onNode(hasText(REMINDER_TITLE, substring = true) and isToggleable()).performScrollTo()

    private fun reminderOffer(): SemanticsNodeInteraction =
        composeRule.onNode(hasText(REMINDER_OFFER) and hasClickAction()).performScrollTo()

    private fun unclippedTopOf(text: String): Dp =
        composeRule.onNodeWithText(text, substring = true).getUnclippedBoundsInRoot().top

    @Test
    fun `sends the sign-out from Settings`() {
        draw(loaded)

        composeRule.onNode(hasText(SIGN_OUT) and hasClickAction()).performScrollTo().performClick()

        assertEquals(listOf<SettingsIntent>(SettingsIntent.SignOutTapped), sentIntents)
    }

    @Test
    fun `keeps the sign-out at the foot of Settings, under the reminder`() {
        draw(loaded)

        assertTrue(unclippedTopOf(REMINDER_TITLE) < unclippedTopOf(SIGN_OUT))
    }

    @Test
    fun `keeps the sign-out on settings that failed to read`() {
        draw(SettingsUiState.Failed)

        composeRule.onNode(hasText(SIGN_OUT) and hasClickAction()).performScrollTo().performClick()

        assertEquals(listOf<SettingsIntent>(SettingsIntent.SignOutTapped), sentIntents)
    }

    @Test
    fun `keeps the sign-out while Settings loads`() {
        draw(SettingsUiState.Loading)

        composeRule.onNode(hasText(SIGN_OUT) and hasClickAction()).performScrollTo().performClick()

        assertEquals(listOf<SettingsIntent>(SettingsIntent.SignOutTapped), sentIntents)
    }

    @Test
    fun `holds the sign-out while it is under way`() {
        draw(SettingsUiState.SigningOut(kept = loaded))

        composeRule
            .onNode(hasContentDescription(SIGN_OUT) and hasClickAction())
            .assertIsDisplayed()
            .assertIsNotEnabled()
    }

    @Test
    fun `announces the sign-out as waiting while the session ends`() {
        draw(SettingsUiState.SigningOut(kept = loaded))

        composeRule
            .onNode(hasContentDescription(SIGN_OUT) and hasClickAction())
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, WAITING))
    }

    @Test
    fun `sends nothing from the sign-out while the session ends`() {
        draw(SettingsUiState.SigningOut(kept = loaded))

        composeRule.onNode(hasContentDescription(SIGN_OUT) and hasClickAction()).performClick()

        assertEquals(emptyList<SettingsIntent>(), sentIntents)
    }

    @Test
    fun `keeps Help language and the reminder shown while signing out`() {
        draw(SettingsUiState.SigningOut(kept = loaded))

        composeRule.onNodeWithText(HELP_LANGUAGE, useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(REMINDER_TITLE, useUnmergedTree = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `draws both Help language radios disabled while signing out`() {
        draw(SettingsUiState.SigningOut(kept = loaded))

        radioOf(SPANISH).assertIsNotEnabled()
        radioOf(NONE).assertIsNotEnabled()
    }

    @Test
    fun `draws the reminder switch disabled while signing out`() {
        draw(SettingsUiState.SigningOut(kept = loaded))

        reminderSwitch().assertIsNotEnabled()
    }

    @Test
    fun `draws the reminder offer disabled while signing out`() {
        draw(SettingsUiState.SigningOut(kept = offered))

        reminderOffer().assertIsNotEnabled()
    }

    @Test
    fun `draws both Help language radios enabled on loaded settings`() {
        draw(loaded)

        radioOf(SPANISH).assertIsEnabled()
        radioOf(NONE).assertIsEnabled()
    }

    @Test
    fun `draws the reminder switch enabled on loaded settings`() {
        draw(loaded)

        reminderSwitch().assertIsEnabled()
    }

    @Test
    fun `draws the reminder offer enabled on loaded settings`() {
        draw(offered)

        reminderOffer().assertIsEnabled()
    }

    @Test
    fun `draws the working dots and the waiting line in place of the sign-out's label`() {
        draw(SettingsUiState.SigningOut(kept = loaded))

        composeRule.onNodeWithTag(WORKING_DOTS, useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(WAITING, useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `draws no working dots while nothing is under way`() {
        draw(loaded)

        composeRule.onNodeWithTag(WORKING_DOTS, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `holds the sign-out at the touch minimum in height`() {
        draw(loaded)

        val target: DpRect = composeRule.onNode(hasText(SIGN_OUT) and hasClickAction()).getUnclippedBoundsInRoot()

        assertTrue(target.bottom - target.top >= MyGameSizes.control)
    }

    @Test
    fun `holds the sign-out at the touch minimum in width`() {
        draw(loaded)

        val target: DpRect = composeRule.onNode(hasText(SIGN_OUT) and hasClickAction()).getUnclippedBoundsInRoot()

        assertTrue(target.right - target.left >= MyGameSizes.control)
    }
}
