package com.emm.mygame.feature.account.signin

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val UNREACHABLE_LINE: String =
    "No hemos podido hablar con el servidor. Vuelve a intentarlo en un momento."

private const val CHECKING_LINE: String = "Estamos leyendo tu sesión…"

private val isAnnouncedPolitely: SemanticsMatcher =
    SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)

@RunWith(RobolectricTestRunner::class)
class SignInScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `offers the email field to autofill as an email address`() {
        draw(blankForm)

        field("Correo").assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentType, ContentType.EmailAddress))
    }

    @Test
    fun `offers the password field to autofill as the current password`() {
        draw(blankForm)

        field("Contraseña").assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentType, ContentType.Password))
    }

    @Test
    fun `opens the reset request from the link under the form`() {
        var resetRequestsOpened: Int = 0
        draw(blankForm, onForgotPasswordOpen = { resetRequestsOpened += 1 })

        composeRule.onNodeWithText("¿Has olvidado tu contraseña?").performScrollTo().performClick()

        assertEquals(1, resetRequestsOpened)
    }

    @Test
    fun `opens no reset request while a sign-in is in flight`() {
        var resetRequestsOpened: Int = 0
        draw(submittingForm, onForgotPasswordOpen = { resetRequestsOpened += 1 })

        composeRule.onNodeWithText("¿Has olvidado tu contraseña?").performScrollTo().performClick()

        assertEquals(0, resetRequestsOpened)
    }

    @Test
    fun `draws the app's name over the unreachable line when the session check cannot reach the api`() {
        draw(SignInUiState.SessionUnreachable)

        composeRule.onNode(isHeading() and hasText("Townword")).assertIsDisplayed()
        composeRule.onNodeWithText(UNREACHABLE_LINE).assertIsDisplayed()
    }

    @Test
    fun `asks for another session check from the retry under the unreachable line`() {
        val intents: MutableList<SignInIntent> = mutableListOf()
        draw(SignInUiState.SessionUnreachable, onIntent = intents::add)

        composeRule.onNodeWithText("Volver a intentarlo").performClick()

        assertEquals(listOf<SignInIntent>(SignInIntent.RetryTapped), intents)
    }

    @Test
    fun `draws no part of the form when the session check cannot reach the api`() {
        draw(SignInUiState.SessionUnreachable)

        composeRule.onNodeWithText(UNREACHABLE_LINE).assertIsDisplayed()
        assertNoFormIsDrawn()
    }

    @Test
    fun `draws no part of the form while the session is checked`() {
        draw(SignInUiState.CheckingSession)

        composeRule.onNodeWithText(CHECKING_LINE).assertIsDisplayed()
        assertNoFormIsDrawn()
    }

    @Test
    fun `announces the session check and its failure`() {
        val shown: MutableState<SignInUiState> = mutableStateOf(SignInUiState.CheckingSession)
        composeRule.setContent {
            MyGameTheme {
                SignInScreen(state = shown.value, onIntent = {}, onSignUpOpen = {}, onForgotPasswordOpen = {})
            }
        }
        composeRule.onNodeWithText(CHECKING_LINE).assert(isAnnouncedPolitely)

        shown.value = SignInUiState.SessionUnreachable

        composeRule.onNodeWithText(UNREACHABLE_LINE).assert(isAnnouncedPolitely)
    }

    private fun assertNoFormIsDrawn() {
        composeRule.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        listOf("Entra en tu pueblo", "Entrar", "¿Has olvidado tu contraseña?", "Crea tu cuenta")
            .forEach { formLine: String -> composeRule.onNodeWithText(formLine).assertDoesNotExist() }
    }

    private fun draw(
        state: SignInUiState,
        onIntent: (SignInIntent) -> Unit = {},
        onForgotPasswordOpen: () -> Unit = {},
    ) {
        composeRule.setContent {
            MyGameTheme {
                SignInScreen(
                    state = state,
                    onIntent = onIntent,
                    onSignUpOpen = {},
                    onForgotPasswordOpen = onForgotPasswordOpen,
                )
            }
        }
    }

    private val blankForm: SignInUiState = SignInUiState.Form(
        email = "",
        password = "",
        status = SignInUiState.FormStatus.Idle,
        isSessionEnded = false,
    )

    private val submittingForm: SignInUiState = SignInUiState.Form(
        email = "ines@sotoverde.es",
        password = "contraseña-larga",
        status = SignInUiState.FormStatus.Submitting,
        isSessionEnded = false,
    )

    private fun field(label: String): SemanticsNodeInteraction =
        composeRule.onNode(hasSetTextAction() and hasContentDescription(label))
}
