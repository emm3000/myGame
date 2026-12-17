package com.emm.mygame.navigation

import androidx.navigation3.runtime.NavKey
import com.emm.mygame.Destination
import com.emm.mygame.feature.shell.bar.Tab
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigatorPlacementTest : NavigatorFixture() {

    @Test
    fun `opens the placement above the lessons`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Lessons)

        navigatorOf(backStack).openOnTab(Destination.Placement)

        assertEquals(listOf(Destination.Today, Destination.Lessons, Destination.Placement), backStack)
    }

    @Test
    fun `returns to the lessons from the placement`() {
        val backStack: MutableList<NavKey> =
            mutableListOf(Destination.Today, Destination.Lessons, Destination.Placement)

        navigatorOf(backStack).openTab(Tab.Learn)

        assertEquals(listOf(Destination.Today, Destination.Lessons), backStack)
    }

    @Test
    fun `opens no placement from sign-in`() {
        val backStack: MutableList<NavKey> = mutableListOf(signIn)

        navigatorOf(backStack).openOnTab(Destination.Placement)

        assertEquals(listOf<NavKey>(signIn), backStack)
    }

    @Test
    fun `opens no placement while signing out`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Lessons)
        val navigator: Navigator = navigatorOf(backStack)
        navigator.signingOut()

        navigator.openOnTab(Destination.Placement)

        assertEquals(listOf(Destination.Today, Destination.Lessons), backStack)
    }
}
