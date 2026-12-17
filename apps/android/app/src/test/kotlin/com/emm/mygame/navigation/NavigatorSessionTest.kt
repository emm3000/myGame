package com.emm.mygame.navigation

import androidx.navigation3.runtime.NavKey
import com.emm.mygame.Destination
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.feature.shell.bar.Tab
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
    fun `opens Today alone once signed up`() {
        val backStack: MutableList<NavKey> = mutableListOf(signIn, Destination.SignUp)

        navigatorOf(backStack).signedIn()

        assertEquals(listOf<NavKey>(Destination.Today), backStack)
    }

    @Test
    fun `opens Today alone once signed in`() {
        val backStack: MutableList<NavKey> = mutableListOf(signIn)

        navigatorOf(backStack).signedIn()

        assertEquals(listOf<NavKey>(Destination.Today), backStack)
    }

    @Test
    fun `opens the lessons as the Learn tab`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Settings)

        navigatorOf(backStack).openTab(Tab.Learn)

        assertEquals(listOf(Destination.Today, Destination.Lessons), backStack)
    }

    @Test
    fun `keeps one Learn screen when it is opened twice`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Lessons)

        navigatorOf(backStack).openTab(Tab.Learn)

        assertEquals(listOf(Destination.Today, Destination.Lessons), backStack)
    }

    @Test
    fun `opens no lessons above sign-in`() {
        val backStack: MutableList<NavKey> = mutableListOf(signIn)

        navigatorOf(backStack).openTab(Tab.Learn)

        assertEquals(listOf<NavKey>(signIn), backStack)
    }

    @Test
    fun `stays on the lessons on a back gesture while signing out`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Lessons)
        val navigator: Navigator = navigatorOf(backStack)
        navigator.signingOut()

        navigator.back()

        assertEquals(listOf(Destination.Today, Destination.Lessons), backStack)
    }

    @Test
    fun `opens no lessons while signing out`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Settings)
        val navigator: Navigator = navigatorOf(backStack)
        navigator.signingOut()

        navigator.openTab(Tab.Learn)

        assertEquals(listOf(Destination.Today, Destination.Settings), backStack)
    }

    @Test
    fun `returns to Today on back from the lessons`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Lessons)

        navigatorOf(backStack).back()

        assertEquals(listOf<NavKey>(Destination.Today), backStack)
    }

    @Test
    fun `returns to Today from the lessons on the Today tab`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Lessons)

        navigatorOf(backStack).openTab(Tab.Today)

        assertEquals(listOf<NavKey>(Destination.Today), backStack)
    }

    @Test
    fun `returns to sign-in alone once signed out`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Lessons, courseText)

        navigatorOf(backStack).signedOut(isSessionEnded = false)

        assertEquals(listOf(signIn), backStack)
    }

    @Test
    fun `deletes every take once signed out`() {
        val recorder: FakePhoneRecorder = recorderHoldingTakes()

        navigatorOf(mutableListOf(Destination.Today), recorder).signedOut(isSessionEnded = false)

        assertEquals(emptySet<String>(), recorder.heldFrames)
    }

    @Test
    fun `deletes every take when the session ends`() = runTest {
        val recorder: FakePhoneRecorder = recorderHoldingTakes()

        navigatorOf(mutableListOf(Destination.Today), recorder).followSessionEnds(flowOf(Unit))

        assertEquals(emptySet<String>(), recorder.heldFrames)
    }

    @Test
    fun `disables the tabs while signing out`() {
        val navigator: Navigator = navigatorOf(mutableListOf(Destination.Today, Destination.Settings))

        navigator.signingOut()

        assertFalse(navigator.areLinksEnabled)
    }

    @Test
    fun `enables the tabs again for the next session`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Settings)
        val navigator: Navigator = navigatorOf(backStack)
        navigator.signingOut()
        navigator.signedOut(isSessionEnded = false)

        navigator.signedIn()
        navigator.openTab(Tab.Learn)

        assertEquals(true to listOf(Destination.Today, Destination.Lessons), navigator.areLinksEnabled to backStack)
    }

    @Test
    fun `leaves sign-in alone with the session-ended line when the session ends on any signed-in screen`() = runTest {
        val signedInStacks: List<MutableList<NavKey>> = listOf(
            mutableListOf(Destination.Today),
            mutableListOf(Destination.Today, Destination.Settings),
            mutableListOf(Destination.Today, Destination.Lessons, courseText),
            mutableListOf(Destination.Today, Destination.Lessons),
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
}
