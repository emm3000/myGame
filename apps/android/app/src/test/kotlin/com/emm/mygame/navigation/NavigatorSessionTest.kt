package com.emm.mygame.navigation

import androidx.navigation3.runtime.NavKey
import com.emm.mygame.Destination
import com.emm.mygame.core.model.account.EmailVerificationToken
import com.emm.mygame.core.model.account.PasswordResetToken
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.model.voice.TakeName
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakeTalkTakes
import com.emm.mygame.feature.shell.bar.Tab
import kotlin.time.Instant
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Test

class NavigatorSessionTest : NavigatorFixture() {

    private val recordedFrames: List<String> = listOf("This is my home.", "I drink water.")

    private fun recorderHoldingTakes(): FakePhoneRecorder {
        val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)
        recordedFrames.forEach(recorder::holdTake)
        FakeTalkTakes(recorder).holdKept(TalkTask.Bug, Instant.parse("2026-12-24T09:00:00Z"))
        return recorder
    }

    @Test
    fun `opens sign-up above sign-in`() {
        val backStack: MutableList<NavKey> = mutableListOf(signIn)

        navigatorOf(backStack).openSignUp()

        assertEquals(listOf(signIn, Destination.SignUp), backStack)
    }

    @Test
    fun `returns to sign-in on back from sign-up`() {
        val backStack: MutableList<NavKey> = mutableListOf(signIn, Destination.SignUp)

        navigatorOf(backStack).back()

        assertEquals(listOf(signIn), backStack)
    }

    @Test
    fun `returns to the sign-in below when sign-up links to it`() {
        val backStack: MutableList<NavKey> = mutableListOf(signIn, Destination.SignUp)

        navigatorOf(backStack).openSignIn()

        assertEquals(listOf(signIn), backStack)
    }

    @Test
    fun `opens the reset request above sign-in`() {
        val backStack: MutableList<NavKey> = mutableListOf(signIn)

        navigatorOf(backStack).openForgotPassword()

        assertEquals(listOf(signIn, Destination.ForgotPassword), backStack)
    }

    @Test
    fun `returns to sign-in on back from the reset request`() {
        val backStack: MutableList<NavKey> = mutableListOf(signIn, Destination.ForgotPassword)

        navigatorOf(backStack).back()

        assertEquals(listOf(signIn), backStack)
    }

    @Test
    fun `returns to the sign-in below when the reset request links to it`() {
        val backStack: MutableList<NavKey> = mutableListOf(signIn, Destination.ForgotPassword)

        navigatorOf(backStack).openSignIn()

        assertEquals(listOf(signIn), backStack)
    }

    @Test
    fun `opens no reset request above sign-up`() {
        val backStack: MutableList<NavKey> = mutableListOf(signIn, Destination.SignUp)

        navigatorOf(backStack).openForgotPassword()

        assertEquals(listOf(signIn, Destination.SignUp), backStack)
    }

    @Test
    fun `leaves the last screen to the system on back`() {
        val backStack: MutableList<NavKey> = mutableListOf(signIn)

        navigatorOf(backStack).back()

        assertEquals(listOf(signIn), backStack)
    }

    @Test
    fun `opens Home alone once signed up`() {
        val backStack: MutableList<NavKey> = mutableListOf(signIn, Destination.SignUp)

        navigatorOf(backStack).signedIn()

        assertEquals(listOf<NavKey>(Destination.Home), backStack)
    }

    @Test
    fun `opens Home alone once signed in`() {
        val backStack: MutableList<NavKey> = mutableListOf(signIn)

        navigatorOf(backStack).signedIn()

        assertEquals(listOf<NavKey>(Destination.Home), backStack)
    }

    @Test
    fun `opens the reviews due as the Review tab`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home, Destination.Me, Destination.Settings)

        navigatorOf(backStack).openTab(Tab.Review)

        assertEquals(listOf(Destination.Home, Destination.ReviewTab), backStack)
    }

    @Test
    fun `keeps one Review screen when it is opened twice`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home, Destination.ReviewTab)

        navigatorOf(backStack).openTab(Tab.Review)

        assertEquals(listOf(Destination.Home, Destination.ReviewTab), backStack)
    }

    @Test
    fun `opens no lessons above sign-in`() {
        val backStack: MutableList<NavKey> = mutableListOf(signIn)

        navigatorOf(backStack).openTab(Tab.Review)

        assertEquals(listOf<NavKey>(signIn), backStack)
    }

    @Test
    fun `stays on Review on a back gesture while signing out`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home, Destination.ReviewTab)
        val navigator: Navigator = navigatorOf(backStack)
        navigator.signingOut()

        navigator.back()

        assertEquals(listOf(Destination.Home, Destination.ReviewTab), backStack)
    }

    @Test
    fun `opens no lessons while signing out`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home, Destination.Me, Destination.Settings)
        val navigator: Navigator = navigatorOf(backStack)
        navigator.signingOut()

        navigator.openTab(Tab.Review)

        assertEquals(listOf(Destination.Home, Destination.Me, Destination.Settings), backStack)
    }

    @Test
    fun `returns to Home on back from Review`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home, Destination.ReviewTab)

        navigatorOf(backStack).back()

        assertEquals(listOf<NavKey>(Destination.Home), backStack)
    }

    @Test
    fun `returns to Home from Review on the Home tab`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home, Destination.ReviewTab)

        navigatorOf(backStack).openTab(Tab.Home)

        assertEquals(listOf<NavKey>(Destination.Home), backStack)
    }

    @Test
    fun `returns to sign-in alone once signed out`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home, Destination.ReviewTab, courseText)

        navigatorOf(backStack).signedOut(isSessionEnded = false)

        assertEquals(listOf(signIn), backStack)
    }

    @Test
    fun `deletes every take once signed out`() {
        val recorder: FakePhoneRecorder = recorderHoldingTakes()

        navigatorOf(mutableListOf(Destination.Home), recorder).signedOut(isSessionEnded = false)

        assertEquals(emptySet<String>() to emptySet<TakeName>(), recorder.heldFrames to recorder.heldKeptTakes)
    }

    @Test
    fun `deletes every take when the session ends`() = runTest {
        val recorder: FakePhoneRecorder = recorderHoldingTakes()

        navigatorOf(mutableListOf(Destination.Home), recorder).followSessionEnds(flowOf(Unit))

        assertEquals(emptySet<String>() to emptySet<TakeName>(), recorder.heldFrames to recorder.heldKeptTakes)
    }

    @Test
    fun `disables the tabs while signing out`() {
        val navigator: Navigator = navigatorOf(mutableListOf(Destination.Home, Destination.Me, Destination.Settings))

        navigator.signingOut()

        assertFalse(navigator.areLinksEnabled)
    }

    @Test
    fun `enables the tabs again for the next session`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home, Destination.Me, Destination.Settings)
        val navigator: Navigator = navigatorOf(backStack)
        navigator.signingOut()
        navigator.signedOut(isSessionEnded = false)

        navigator.signedIn()
        navigator.openTab(Tab.Review)

        assertEquals(true to listOf(Destination.Home, Destination.ReviewTab), navigator.areLinksEnabled to backStack)
    }

    @Test
    fun `leaves sign-in alone with the session-ended line when the session ends on any signed-in screen`() = runTest {
        val signedInStacks: List<MutableList<NavKey>> = listOf(
            mutableListOf(Destination.Home),
            mutableListOf(Destination.Home, Destination.Me, Destination.Settings),
            mutableListOf(Destination.Home, Destination.ReviewTab, courseText),
            mutableListOf(Destination.Home, Destination.ReviewTab),
        )

        signedInStacks.forEach { backStack: MutableList<NavKey> ->
            navigatorOf(backStack).followSessionEnds(flowOf(Unit))

            assertEquals(listOf(sessionEndedSignIn), backStack)
        }
    }

    @Test
    fun `shows the session-ended line when the session ends on a plain sign-in`() = runTest {
        val backStack: MutableList<NavKey> = mutableListOf(signIn)

        navigatorOf(backStack).followSessionEnds(flowOf(Unit))

        assertEquals(listOf(sessionEndedSignIn), backStack)
    }

    @Test
    fun `keeps the sign-in it shows when the session ends again`() = runTest {
        val shown: Destination.SignIn = Destination.SignIn(isSessionEnded = true)
        val backStack: MutableList<NavKey> = mutableListOf(shown)

        navigatorOf(backStack).followSessionEnds(flowOf(Unit, Unit))

        assertSame(shown, backStack.single())
    }

    @Test
    fun `leaves sign-in alone without the session-ended line when the token becomes unreadable`() = runTest {
        val signedInStacks: List<MutableList<NavKey>> = listOf(
            mutableListOf(Destination.Home),
            mutableListOf(Destination.Home, Destination.Me, Destination.Settings),
            mutableListOf(Destination.Home, Destination.ReviewTab, courseText),
        )

        signedInStacks.forEach { backStack: MutableList<NavKey> ->
            navigatorOf(backStack).followUnreadableTokens(flowOf(Unit, Unit))

            assertEquals(listOf<NavKey>(signIn), backStack)
        }
    }

    @Test
    fun `keeps every take when the token becomes unreadable`() = runTest {
        val recorder: FakePhoneRecorder = recorderHoldingTakes()
        val held: Set<TakeName> = recorder.heldKeptTakes

        navigatorOf(mutableListOf(Destination.Home), recorder).followUnreadableTokens(flowOf(Unit))

        assertEquals(recordedFrames.toSet() to held, recorder.heldFrames to recorder.heldKeptTakes)
    }

    @Test
    fun `changes nothing when an unreadable token is reported over a stack that is not signed in`() = runTest {
        val signedOutStacks: List<List<NavKey>> = listOf(
            listOf(signIn),
            listOf(sessionEndedSignIn),
            listOf(signIn, Destination.SignUp),
            listOf(signIn, Destination.ForgotPassword),
            listOf(Destination.ResetPassword(PasswordResetToken("mailed-token"))),
            listOf(Destination.VerifyEmail(EmailVerificationToken("mailed-token"))),
        )

        signedOutStacks.forEach { shown: List<NavKey> ->
            val backStack: MutableList<NavKey> = shown.toMutableList()

            navigatorOf(backStack).followUnreadableTokens(flowOf(Unit))

            assertEquals(shown, backStack)
        }
    }

    @Test
    fun `leaves a tapped sign-out to finish when the token becomes unreadable meanwhile`() = runTest {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home, Destination.Me, Destination.Settings)
        val navigator: Navigator = navigatorOf(backStack)
        navigator.signingOut()

        navigator.followUnreadableTokens(flowOf(Unit))

        assertEquals(listOf(Destination.Home, Destination.Me, Destination.Settings), backStack)
    }
}
