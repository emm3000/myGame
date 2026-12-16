package com.emm.mygame.feature.account.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.account.PlayerLanguageReader
import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.account.RestoreResult
import com.emm.mygame.core.model.account.SessionRepository
import com.emm.mygame.core.model.account.SignedInPlayer
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.reminder.ReminderNotifications
import com.emm.mygame.core.model.reminder.StudyReminderChoice
import com.emm.mygame.core.model.reminder.StudyReminderSettings
import com.emm.mygame.core.model.theme.ThemePick
import com.emm.mygame.core.model.theme.ThemeSettings
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakePlayerLanguageReader
import com.emm.mygame.core.testing.FakeReminderNotifications
import com.emm.mygame.core.testing.FakeSessionRepository
import com.emm.mygame.core.testing.FakeStudyReminderSettings
import com.emm.mygame.core.testing.FakeThemeSettings
import com.emm.mygame.feature.account.accountBindings
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.core.KoinApplication
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner

private const val SIGN_OUT: String = "Salir"
private const val SPANISH_CHOICE: String = "Español: una traducción junto a cada palabra nueva"
private const val NONE_CHOICE: String = "Ninguno: todo en inglés, con definiciones en inglés"
private const val LIGHT_CHOICE: String = "Claro"
private const val DARK_CHOICE: String = "Oscuro"

@RunWith(RobolectricTestRunner::class)
class SettingsRouteTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val sessions: FakeSessionRepository = FakeSessionRepository()

    private val heldScaffold: MutableStateFlow<PlayerScaffold?> = MutableStateFlow(PlayerScaffold.Spanish)

    private val themes: FakeThemeSettings = FakeThemeSettings(ThemePick.System)

    private var signingOuts: Int = 0

    private var signedOuts: Int = 0

    private val graph: KoinApplication = koinApplication {
        allowOverride(false)
        modules(
            accountBindings,
            module {
                single<SessionRepository> { sessions }
                single<PlayerLanguageReader> { FakePlayerLanguageReader(scaffold = heldScaffold) }
                single<StudyReminderSettings> { FakeStudyReminderSettings(StudyReminderChoice.firstChoice) }
                single<ReminderNotifications> { FakeReminderNotifications(areAllowed = true, canAsk = true) }
                single<LearnerRepository> { FakeLearnerRepository() }
                single<ThemeSettings> { themes }
            },
        )
    }

    private val route: @Composable () -> Unit = {
        KoinIsolatedContext(context = graph) {
            MyGameTheme {
                SettingsRoute(
                    rememberNotificationAsk = { { } },
                    navigation = SettingsNavigation(
                        onNotificationSettingsOpen = {},
                        onSigningOut = { signingOuts += 1 },
                        onSignedOut = { signedOuts += 1 },
                    ),
                )
            }
        }
    }

    private fun shownSettings(): StateRestorationTester {
        sessions.answerRestore(RestoreResult.SignedIn(SignedInPlayer("ines@example.com", true, PlayerScaffold.Spanish)))
        val restoration: StateRestorationTester = StateRestorationTester(composeRule)
        restoration.setContent(route)
        composeRule.waitUntil { composeRule.onAllNodes(hasText(SIGN_OUT)).fetchSemanticsNodes().isNotEmpty() }
        return restoration
    }

    private fun choice(label: String): SemanticsNodeInteraction =
        composeRule.onNode(isSelectable() and hasText(label)).performScrollTo()

    private fun tapSignOut() {
        composeRule.onNode(hasText(SIGN_OUT) and hasClickAction()).performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `draws the help language the player's language holds over the one the session read`() {
        heldScaffold.value = PlayerScaffold.None

        shownSettings()

        choice(NONE_CHOICE).assertIsSelected()
        choice(SPANISH_CHOICE).assertIsNotSelected()
    }

    @Test
    fun `draws the stored theme and stores the one the player taps`() {
        themes.choose(ThemePick.Dark)
        shownSettings()

        choice(LIGHT_CHOICE).performClick()
        composeRule.waitForIdle()

        assertEquals(ThemePick.Light, themes.pick.value)
        choice(LIGHT_CHOICE).assertIsSelected()
        choice(DARK_CHOICE).assertIsNotSelected()
    }

    @Test
    fun `calls onSigningOut once when the screen is rebuilt mid-sign-out`() {
        val restoration: StateRestorationTester = shownSettings()
        tapSignOut()

        restoration.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        assertEquals(1, signingOuts)
    }

    @Test
    fun `calls onSignedOut once the session has ended`() {
        shownSettings()
        sessions.answerSignOut()

        tapSignOut()

        assertEquals(1, signedOuts)
    }
}
