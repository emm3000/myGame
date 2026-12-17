package com.emm.mygame.navigation

import androidx.navigation3.runtime.NavKey
import com.emm.mygame.Destination
import com.emm.mygame.feature.shell.bar.Tab
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigatorPlacementTest : NavigatorFixture() {

    @Test
    fun `opens the placement above Home`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home)

        navigatorOf(backStack).openOnTab(Destination.Placement)

        assertEquals(listOf(Destination.Home, Destination.Placement), backStack)
    }

    @Test
    fun `returns to Home from the placement`() {
        val backStack: MutableList<NavKey> =
            mutableListOf(Destination.Home, Destination.Placement)

        navigatorOf(backStack).openTab(Tab.Home)

        assertEquals(listOf(Destination.Home), backStack)
    }

    @Test
    fun `opens no placement from sign-in`() {
        val backStack: MutableList<NavKey> = mutableListOf(signIn)

        navigatorOf(backStack).openOnTab(Destination.Placement)

        assertEquals(listOf<NavKey>(signIn), backStack)
    }

    @Test
    fun `opens no placement while signing out`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home)
        val navigator: Navigator = navigatorOf(backStack)
        navigator.signingOut()

        navigator.openOnTab(Destination.Placement)

        assertEquals(listOf(Destination.Home), backStack)
    }
}
