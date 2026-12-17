package com.emm.mygame.navigation

import androidx.navigation3.runtime.NavKey
import com.emm.mygame.Destination
import com.emm.mygame.feature.shell.bar.Tab
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigatorReviewsTest : NavigatorFixture() {

    @Test
    fun `opens the reviews above Home`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home)

        navigatorOf(backStack).openReviews()

        assertEquals(listOf(Destination.Home, Destination.Review), backStack)
    }

    @Test
    fun `opens the reviews above Review`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home, Destination.ReviewTab)

        navigatorOf(backStack).openReviews()

        assertEquals(listOf(Destination.Home, Destination.ReviewTab, Destination.Review), backStack)
    }

    @Test
    fun `opens the reviews once on a double tap`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home)
        val navigator: Navigator = navigatorOf(backStack)

        navigator.openReviews()
        navigator.openReviews()

        assertEquals(listOf(Destination.Home, Destination.Review), backStack)
    }

    @Test
    fun `returns to Home on back from the review`() {
        val backStack: MutableList<NavKey> = mutableListOf(
            Destination.Home,
            Destination.Review,
        )

        navigatorOf(backStack).back()

        assertEquals(listOf(Destination.Home), backStack)
    }

    @Test
    fun `returns to Review on back from a review opened there`() {
        val backStack: MutableList<NavKey> = mutableListOf(
            Destination.Home,
            Destination.ReviewTab,
            Destination.Review,
        )

        navigatorOf(backStack).back()

        assertEquals(listOf(Destination.Home, Destination.ReviewTab), backStack)
    }

    @Test
    fun `returns to Home on its tab from a review`() {
        val backStack: MutableList<NavKey> = mutableListOf(
            Destination.Home,
            Destination.Review,
        )

        navigatorOf(backStack).openTab(Tab.Home)

        assertEquals(listOf<NavKey>(Destination.Home), backStack)
    }

    @Test
    fun `leaves sign-in alone when the session ends on a review`() {
        val backStack: MutableList<NavKey> = mutableListOf(
            Destination.Home,
            Destination.Review,
        )

        navigatorOf(backStack).signedOut(isSessionEnded = true)

        assertEquals(listOf<NavKey>(sessionEndedSignIn), backStack)
    }

    @Test
    fun `opens no reviews while signing out`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home)
        val navigator: Navigator = navigatorOf(backStack)
        navigator.signingOut()

        navigator.openReviews()

        assertEquals(listOf(Destination.Home), backStack)
    }
}
