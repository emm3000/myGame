package com.emm.mygame.feature.account.signup

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.account.SessionRepository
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
class SignUpRouteTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val graph: KoinApplication = koinApplication {
        allowOverride(false)
        modules(
            accountBindings,
            module {
                single<SessionRepository> { FakeSessionRepository() }
            },
        )
    }

    @Test
    @Config(qualifiers = "es-rMX")
    fun `preselects es on a Spanish phone`() {
        drawSignUp()

        option("Español: una traducción junto a cada palabra nueva").assertIsSelected()
    }

    @Test
    @Config(qualifiers = "en-rUS")
    fun `preselects none on an English phone`() {
        drawSignUp()

        option("None: everything in English, with English definitions").assertIsSelected()
    }

    private fun drawSignUp() {
        composeRule.setContent {
            KoinIsolatedContext(context = graph) {
                MyGameTheme {
                    SignUpRoute(onSignedIn = {}, onSignInOpen = {})
                }
            }
        }
    }

    private fun option(label: String): SemanticsNodeInteraction = composeRule.onNode(isSelectable() and hasText(label))
}
