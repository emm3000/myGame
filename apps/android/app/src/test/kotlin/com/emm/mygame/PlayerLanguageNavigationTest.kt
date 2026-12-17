package com.emm.mygame

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.mygame.core.designsystem.navigation.NAVIGATION_BAR
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.account.PlayerChromePhase
import com.emm.mygame.core.model.account.PlayerLanguage
import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.account.RestoreResult
import com.emm.mygame.core.model.account.SignInResult
import com.emm.mygame.core.model.account.SignedInPlayer
import com.emm.mygame.core.testing.FakePlayerLanguageReader
import com.emm.mygame.core.testing.FakeSessionRepository
import com.emm.mygame.navigation.AppNavigation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en")
class PlayerLanguageNavigationTest {

    @get:Rule
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    private val sessions: FakeSessionRepository = FakeSessionRepository()

    private val latestRead: MutableStateFlow<PlayerLanguage?> = MutableStateFlow(null)

    private val app: FakeAppGraph = FakeAppGraph(
        ports = fakePortBindings(
            sessions = sessions,
            languages = FakePlayerLanguageReader(language = latestRead),
        ),
    )

    private fun showHome(language: PlayerLanguage) {
        show(language, Destination.Home)
        composeRule.waitUntil(WAIT_MILLIS) { headingsOf("Home") + headingsOf("Inicio") > 0 }
    }

    private fun showSettings(language: PlayerLanguage) {
        show(language, Destination.Home, Destination.Me, Destination.Settings)
        waitForLine("Sign out", "Salir")
    }

    private fun show(language: PlayerLanguage, vararg destinations: Destination) {
        latestRead.value = language
        composeRule.setContent {
            MyGameTheme {
                KoinIsolatedContext(context = app.graph) {
                    AppNavigation(
                        reminderTaps = emptyFlow(),
                        mailedLinks = emptyFlow(),
                        backStack = rememberNavBackStack(*destinations),
                    )
                }
            }
        }
    }

    private fun showSignIn() {
        sessions.answerRestore(RestoreResult.SignedOut)
        composeRule.setContent {
            MyGameTheme {
                KoinIsolatedContext(context = app.graph) {
                    AppNavigation(reminderTaps = emptyFlow(), mailedLinks = emptyFlow())
                }
            }
        }
    }

    private fun waitForLine(vararg lines: String) {
        composeRule.waitUntil(WAIT_MILLIS) {
            lines.any { line: String -> composeRule.onAllNodes(hasText(line)).fetchSemanticsNodes().isNotEmpty() }
        }
    }

    private fun textField(label: String): SemanticsNodeInteraction =
        composeRule.onNode(hasSetTextAction() and hasContentDescription(label))

    private fun barTab(label: String): SemanticsMatcher =
        hasContentDescription(label) and hasAnyAncestor(hasTestTag(NAVIGATION_BAR))

    private fun headingsOf(line: String): Int =
        composeRule.onAllNodes(hasText(line) and isHeading()).fetchSemanticsNodes().size

    @Test
    fun `draws Home in Spanish on an English phone in the Spanish phase`() {
        showHome(PlayerLanguage(PlayerScaffold.Spanish, PlayerChromePhase.Scaffold))

        assertEquals(1 to 0, headingsOf("Inicio") to headingsOf("Home"))
    }

    @Test
    fun `draws a screen the chrome has not reached in the scaffold language on an English phone`() {
        val unverifiedSpanishPlayer: RestoreResult = RestoreResult.SignedIn(
            SignedInPlayer("ines@example.com", isEmailVerified = false, scaffold = PlayerScaffold.Spanish),
        )
        repeat(SETTINGS_READS) { sessions.answerRestore(unverifiedSpanishPlayer) }

        showSettings(PlayerLanguage(PlayerScaffold.Spanish, PlayerChromePhase.English))

        waitForLine("Confirma tu correo")
        composeRule.onAllNodesWithText("Confirm your email").assertCountEquals(0)
    }

    @Test
    fun `draws the phase of the latest read over the one before it`() {
        showHome(PlayerLanguage(PlayerScaffold.Spanish, PlayerChromePhase.Scaffold))

        latestRead.value = PlayerLanguage(PlayerScaffold.Spanish, PlayerChromePhase.Both)
        composeRule.waitUntil(WAIT_MILLIS) { headingsOf("Home") == 1 }

        assertEquals(1, headingsOf("Inicio"))
        latestRead.value = PlayerLanguage(PlayerScaffold.Spanish, PlayerChromePhase.English)
        composeRule.waitUntil(WAIT_MILLIS) { headingsOf("Inicio") == 0 }
        assertEquals(1, headingsOf("Home"))
    }

    @Test
    fun `keeps Settings in the player's language while it signs out`() {
        showSettings(PlayerLanguage(PlayerScaffold.Spanish, PlayerChromePhase.Scaffold))

        composeRule.onNodeWithText("Salir").performScrollTo().performClick()
        composeRule.waitForIdle()
        latestRead.value = null
        composeRule.waitForIdle()

        composeRule.onAllNodes(hasText("Ajustes") and isHeading()).assertCountEquals(1)
        composeRule.onAllNodes(hasText("Settings") and isHeading()).assertCountEquals(0)
    }

    @Test
    fun `keeps every link open after a sign-out that forgets the player's language`() {
        showSettings(PlayerLanguage(PlayerScaffold.Spanish, PlayerChromePhase.Scaffold))

        composeRule.onNodeWithText("Salir").performScrollTo().performClick()
        composeRule.waitForIdle()
        latestRead.value = null
        sessions.answerSignOut()
        repeat(SIGNED_OUT_READS) { sessions.answerRestore(RestoreResult.SignedOut) }
        waitForLine("Sign in")
        composeRule.onNodeWithText("Create your account").performScrollTo().performClick()
        waitForLine("Create account")
        composeRule.waitForIdle()
        composeRule.onNode(hasClickAction() and hasText("Sign in")).performScrollTo().performClick()

        waitForLine("Sign in")
    }

    @Test
    @OptIn(ExperimentalTestApi::class)
    fun `draws the next player's navigation bar in the phone's English before any language read answers`() {
        val unverifiedEnglishPlayer: SignedInPlayer =
            SignedInPlayer("noah@example.com", isEmailVerified = false, scaffold = PlayerScaffold.None)
        showSettings(PlayerLanguage(PlayerScaffold.Spanish, PlayerChromePhase.Scaffold))

        composeRule.onNodeWithText("Salir").performScrollTo().performClick()
        composeRule.waitForIdle()
        latestRead.value = null
        sessions.answerSignOut()
        waitForLine("Checking your session…")
        composeRule.waitForIdle()
        sessions.answerRestore(RestoreResult.SignedOut)
        composeRule.waitUntilAtLeastOneExists(hasSetTextAction() and hasContentDescription("Email"), WAIT_MILLIS)
        sessions.answerSignIn(SignInResult.SignedIn(unverifiedEnglishPlayer))
        textField("Email").performTextInput("noah@example.com")
        textField("Password").performTextInput("iron-and-wool")
        composeRule.onNode(hasClickAction() and hasText("Sign in")).performScrollTo().performClick()

        composeRule.waitUntilAtLeastOneExists(barTab("Home") or barTab("Inicio"), WAIT_MILLIS)
        composeRule.onAllNodes(barTab("Home")).assertCountEquals(1)
        composeRule.onAllNodes(barTab("Inicio")).assertCountEquals(0)
    }

    @Test
    fun `draws the sign-in in the phone's English whatever the last player read`() {
        latestRead.value = PlayerLanguage(PlayerScaffold.Spanish, PlayerChromePhase.Scaffold)

        showSignIn()

        waitForLine("Sign in")
    }

    @Test
    @Config(qualifiers = "es")
    fun `draws the sign-in in the phone's Spanish`() {
        showSignIn()

        waitForLine("Entra")
    }

    private companion object {
        const val WAIT_MILLIS: Long = 5_000
        const val SIGNED_OUT_READS: Int = 3
        const val SETTINGS_READS: Int = 2
    }
}
