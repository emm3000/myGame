package com.emm.mygame.feature.account.signin

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.account.RestoreResult
import com.emm.mygame.core.model.account.SessionRepository
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakeSessionRepository
import com.emm.mygame.feature.account.accountBindings
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.core.KoinApplication
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en-rUS")
class SignInRouteTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val sessions: FakeSessionRepository = FakeSessionRepository()

    private val graph: KoinApplication = koinApplication {
        allowOverride(false)
        modules(
            accountBindings,
            module {
                single<SessionRepository> { sessions }
                single<PhoneRecorder> { FakePhoneRecorder(isAllowed = true) }
            },
        )
    }

    @Test
    fun `tells the player their session has ended when the destination says so`() {
        sessions.answerRestore(RestoreResult.SignedOut)

        drawSignIn(isSessionEnded = true)
        composeRule.waitUntil { composeRule.onAllNodesWithText(SESSION_ENDED).fetchSemanticsNodes().isNotEmpty() }

        composeRule.onNodeWithText(SESSION_ENDED).assertIsDisplayed()
    }

    @Test
    fun `shows no session notice on a plain sign-in`() {
        sessions.answerRestore(RestoreResult.SignedOut)

        drawSignIn(isSessionEnded = false)
        composeRule.waitUntil { composeRule.onAllNodesWithText(SIGN_IN_TAGLINE).fetchSemanticsNodes().isNotEmpty() }

        composeRule.onNodeWithText(SESSION_ENDED).assertDoesNotExist()
    }

    private fun drawSignIn(isSessionEnded: Boolean) {
        composeRule.setContent {
            KoinIsolatedContext(context = graph) {
                MyGameTheme {
                    SignInRoute(
                        isSessionEnded = isSessionEnded,
                        onSignedIn = {},
                        onSignUpOpen = {},
                        onForgotPasswordOpen = {},
                    )
                }
            }
        }
    }
}

private const val SESSION_ENDED: String = "Your session has ended. Sign in again."

private const val SIGN_IN_TAGLINE: String = "Learn the English you use every day."
