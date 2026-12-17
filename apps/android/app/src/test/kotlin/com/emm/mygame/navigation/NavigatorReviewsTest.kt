package com.emm.mygame.navigation

import androidx.navigation3.runtime.NavKey
import com.emm.mygame.Destination
import com.emm.mygame.feature.shell.bar.Tab
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigatorReviewsTest : NavigatorFixture() {

    @Test
    fun `opens the reviews above Today`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today)

        navigatorOf(backStack).openReviews()

        assertEquals(listOf(Destination.Today, Destination.Review), backStack)
    }

    @Test
    fun `opens the reviews above the lessons`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Lessons)

        navigatorOf(backStack).openReviews()

        assertEquals(listOf(Destination.Today, Destination.Lessons, Destination.Review), backStack)
    }

    @Test
    fun `opens the reviews once on a double tap`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today)
        val navigator: Navigator = navigatorOf(backStack)

        navigator.openReviews()
        navigator.openReviews()

        assertEquals(listOf(Destination.Today, Destination.Review), backStack)
    }

    @Test
    fun `returns to Today on back from the review`() {
        val backStack: MutableList<NavKey> = mutableListOf(
            Destination.Today,
            Destination.Review,
        )

        navigatorOf(backStack).back()

        assertEquals(listOf(Destination.Today), backStack)
    }

    @Test
    fun `returns to the lessons on back from a review opened there`() {
        val backStack: MutableList<NavKey> = mutableListOf(
            Destination.Today,
            Destination.Lessons,
            Destination.Review,
        )

        navigatorOf(backStack).back()

        assertEquals(listOf(Destination.Today, Destination.Lessons), backStack)
    }

    @Test
    fun `returns to Today on its tab from a review`() {
        val backStack: MutableList<NavKey> = mutableListOf(
            Destination.Today,
            Destination.Review,
        )

        navigatorOf(backStack).openTab(Tab.Today)

        assertEquals(listOf<NavKey>(Destination.Today), backStack)
    }

    @Test
    fun `leaves sign-in alone when the session ends on a review`() {
        val backStack: MutableList<NavKey> = mutableListOf(
            Destination.Today,
            Destination.Review,
        )

        navigatorOf(backStack).signedOut(isSessionEnded = true)

        assertEquals(listOf<NavKey>(sessionEndedSignIn), backStack)
    }

    @Test
    fun `opens no reviews while signing out`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today)
        val navigator: Navigator = navigatorOf(backStack)
        navigator.signingOut()

        navigator.openReviews()

        assertEquals(listOf(Destination.Today), backStack)
    }
}
