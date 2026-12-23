package com.emm.mygame.feature.account.settings

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EmailNoticeScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `draws the title and the resend while the email is unverified`() {
        draw(notice(EmailNoticeUiState.Resend.Idle))

        composeRule.onNodeWithText(NOTICE_TITLE).assertIsDisplayed()
        resend().assertIsDisplayed().assertIsEnabled()
    }

    @Test
    fun `reads the title as a heading`() {
        draw(notice(EmailNoticeUiState.Resend.Idle))

        composeRule.onNode(hasText(NOTICE_TITLE) and isHeading()).assertIsDisplayed()
    }

    @Test
    fun `draws nothing once the email is verified`() {
        draw(EmailNoticeUiState.Hidden)

        composeRule.onAllNodesWithText(NOTICE_TITLE).assertCountEquals(0)
        composeRule.onAllNodesWithText(RESEND).assertCountEquals(0)
        assertEquals(0, composeRule.onRoot().fetchSemanticsNode().size.height)
    }

    @Test
    fun `names what the loading reads`() {
        draw(EmailNoticeUiState.Loading)

        composeRule.onNodeWithContentDescription("Estamos viendo si tu correo está confirmado…").assertExists()
    }

    @Test
    fun `says why the session read failed`() {
        draw(EmailNoticeUiState.Failed)

        composeRule.onNodeWithText(UNREACHABLE_LINE).assertIsDisplayed()
    }

    @Test
    fun `offers the retry of a failed session read`() {
        val intents: MutableList<EmailNoticeIntent> = mutableListOf()
        draw(state = EmailNoticeUiState.Failed, onIntent = { intent: EmailNoticeIntent -> intents += intent })

        composeRule.onNodeWithText("Volver a intentarlo").performClick()

        assertEquals(listOf<EmailNoticeIntent>(EmailNoticeIntent.RetryTapped), intents)
    }

    @Test
    fun `asks for the resend from its button`() {
        val intents: MutableList<EmailNoticeIntent> = mutableListOf()
        draw(
            state = notice(EmailNoticeUiState.Resend.Idle),
            onIntent = { intent: EmailNoticeIntent -> intents += intent },
        )

        resend().performClick()

        assertEquals(listOf<EmailNoticeIntent>(EmailNoticeIntent.ResendTapped), intents)
    }

    @Test
    fun `keeps the resend in the layout and blocked while one waits`() {
        draw(notice(EmailNoticeUiState.Resend.Sending))

        composeRule.onNodeWithText(NOTICE_TITLE).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(RESEND).assertIsDisplayed().assertIsNotEnabled()
    }

    @Test
    fun `draws the sent line beside the kept notice`() {
        draw(notice(EmailNoticeUiState.Resend.Sent))

        composeRule.onNodeWithText(SENT_LINE).assertIsDisplayed()
        composeRule.onNodeWithText(NOTICE_TITLE).assertIsDisplayed()
        resend().assertIsEnabled()
    }

    @Test
    fun `draws the mail-not-sent line beside the kept notice`() {
        draw(notice(EmailNoticeUiState.Resend.MailNotSent))

        composeRule.onNodeWithText("No hemos podido enviarlo.").assertIsDisplayed()
        composeRule.onNodeWithText(NOTICE_TITLE).assertIsDisplayed()
        resend().assertIsEnabled()
    }

    @Test
    fun `draws the unreachable line beside the kept notice`() {
        draw(notice(EmailNoticeUiState.Resend.Unreachable))

        composeRule.onNodeWithText(UNREACHABLE_LINE).assertIsDisplayed()
        composeRule.onNodeWithText(NOTICE_TITLE).assertIsDisplayed()
        resend().assertIsEnabled()
    }

    @Test
    fun `draws no outcome line before a resend`() {
        draw(notice(EmailNoticeUiState.Resend.Idle))

        composeRule.onAllNodesWithText(SENT_LINE).assertCountEquals(0)
        composeRule.onAllNodesWithText("No hemos podido enviarlo.").assertCountEquals(0)
    }

    private fun draw(state: EmailNoticeUiState, onIntent: (EmailNoticeIntent) -> Unit = {}) {
        composeRule.setContent {
            MyGameTheme {
                EmailNoticeScreen(state = state, onIntent = onIntent)
            }
        }
    }

    private fun notice(resend: EmailNoticeUiState.Resend): EmailNoticeUiState =
        EmailNoticeUiState.Unverified(resend = resend)

    private fun resend(): SemanticsNodeInteraction = composeRule.onNode(hasClickAction() and hasText(RESEND))

    private companion object {
        const val NOTICE_TITLE: String = "Confirma tu correo"
        const val RESEND: String = "Reenviar"
        const val UNREACHABLE_LINE: String =
            "No hemos podido hablar con el servidor. Vuelve a intentarlo en un momento."
        const val SENT_LINE: String = "Enviado. Revisa tu correo."
    }
}
