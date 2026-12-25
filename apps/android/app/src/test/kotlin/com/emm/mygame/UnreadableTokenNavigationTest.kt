package com.emm.mygame

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.navigation3.runtime.NavKey
import com.emm.mygame.core.designsystem.navigation.NAVIGATION_BAR
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.network.platform.TokenCipher
import com.emm.mygame.core.testing.FakeStudyAnswerSink
import com.emm.mygame.core.testing.FakeTalkTakes
import java.security.ProviderException
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UnreadableTokenNavigationTest : ServedAppFixture() {

    private val failingCipher = FailingCipher()

    override val cipher: TokenCipher = failingCipher

    override val answers: Map<String, String> = mapOf("/learner" to LESSON_READY, "/auth/session" to PLAYER)

    override val slowPaths: Set<String> = setOf("/auth/sign-out")

    private val signIn: Destination = Destination.SignIn(isSessionEnded = false)

    private val signOut: SemanticsMatcher = hasText("Salir") and hasClickAction()

    @Test
    fun `a token that becomes unreadable while the app is open leads to sign-in and keeps the takes and the token`() {
        showingWithAKeptTalk(Destination.Home)
        failingCipher.failNext(Int.MAX_VALUE)

        openTab("Repaso")

        waitFor(hasText("Correo"))
        composeRule.onAllNodesWithText(SESSION_ENDED).assertCountEquals(0)
        assertEquals(listOf<NavKey>(signIn), shownStack())
        assertEquals(2 to "opaque-session", recorder.heldKeptTakes.size to session.readText())
    }

    @Test
    fun `a token that reads again by then returns to Home`() {
        showingWithAKeptTalk(Destination.Home)
        failingCipher.failNext(1)

        openTab("Repaso")

        waitForRequests("/auth/session", count = 1)
        composeRule.waitUntil(WAIT_MILLIS) { shownStack() == listOf<NavKey>(Destination.Home) }
        assertEquals(2 to "opaque-session", recorder.heldKeptTakes.size to session.readText())
    }

    @Test
    fun `a cold open whose token fails one read right after the session check returns to Home`() {
        failingCipher.failNext(1, once = { "/auth/session" in askedPaths })

        showing(repositoriesOver(FakeStudyAnswerSink()), Destination.SignIn(isSessionEnded = false))

        waitForRequests("/auth/session", count = 2)
        composeRule.waitUntil(WAIT_MILLIS) { shownStack() == listOf<NavKey>(Destination.Home) }
    }

    @Test
    fun `a cold open whose token stays unreadable right after the session check shows the form`() {
        failingCipher.failNext(Int.MAX_VALUE, once = { "/auth/session" in askedPaths })

        showing(repositoriesOver(FakeStudyAnswerSink()), Destination.SignIn(isSessionEnded = false))

        waitFor(hasText("Correo"))
        assertEquals(listOf<NavKey>(signIn), shownStack())
    }

    @Test
    fun `a tapped sign-out with an unreadable token still deletes the takes`() {
        showingWithAKeptTalk(Destination.Home, Destination.Me, Destination.Settings)
        waitForRequests("/auth/session", count = 1)
        waitFor(signOut)
        failingCipher.failNext(Int.MAX_VALUE)

        composeRule.onNode(signOut).performScrollTo().performClick()

        waitFor(hasText("Correo"))
        assertEquals(0 to false, recorder.heldKeptTakes.size to session.exists())
    }

    private fun showingWithAKeptTalk(vararg destinations: Destination) {
        FakeTalkTakes(recorder).holdKept(TalkTask.Bug, Instant.parse("2026-12-24T09:00:00Z"))
        showing(repositoriesOver(FakeStudyAnswerSink()), *destinations)
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.waitForIdle()
            "/learner" in askedPaths
        }
        composeRule.waitForIdle()
    }

    private fun openTab(label: String) {
        val tab: SemanticsMatcher =
            hasContentDescription(label) and hasAnyAncestor(hasTestTag(NAVIGATION_BAR)) and hasClickAction()
        waitFor(tab)
        composeRule.onNode(tab).performClick()
    }

    private fun waitForRequests(path: String, count: Int) {
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.waitForIdle()
            askedPaths.count { asked: String -> asked == path } == count
        }
    }

    private fun waitFor(matcher: SemanticsMatcher) {
        composeRule.waitUntil(WAIT_MILLIS) { composeRule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
    }

    private class FailingCipher : TokenCipher {

        private val failuresLeft: AtomicInteger = AtomicInteger()

        @Volatile
        private var isFailureDue: () -> Boolean = { true }

        fun failNext(reads: Int, once: () -> Boolean = { true }) {
            isFailureDue = once
            failuresLeft.set(reads)
        }

        override fun encrypt(plain: ByteArray): ByteArray = plain

        override fun decrypt(sealed: ByteArray): ByteArray {
            if (!isFailureDue()) return sealed
            val left: Int = failuresLeft.getAndUpdate { count: Int -> maxOf(count - 1, 0) }
            if (left > 0) throw ProviderException("The keystore could not decrypt")
            return sealed
        }

        override fun replaceKey(): Unit = error("Reading a token never replaces its key")
    }

    private companion object {
        const val SESSION_ENDED: String = "Tu sesión ha terminado. Entra de nuevo."
        const val PLAYER: String =
            """{"id":"0b6f2f2e-6a43-4a8e-9c4e-2f1d3c4b5a69","email":"ines@sotoverde.es",""" +
                """"emailVerified":true,"scaffold":"es","scaffoldVersion":3,"chromePhase":"both"}"""
    }
}
