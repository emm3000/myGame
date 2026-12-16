package com.emm.mygame.navigation

import androidx.navigation3.runtime.NavKey
import com.emm.mygame.Destination
import com.emm.mygame.feature.shell.bar.Tab
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigatorPlacementTest : NavigatorFixture() {

    @Test
    fun `opens the placement above the school`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.School)

        navigatorOf(backStack).openOnTab(Destination.Placement)

        assertEquals(listOf(Destination.Today, Destination.School, Destination.Placement), backStack)
    }

    @Test
    fun `returns to the school from the placement`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.School, Destination.Placement)

        navigatorOf(backStack).openTab(Tab.Learn)

        assertEquals(listOf(Destination.Today, Destination.School), backStack)
    }

    @Test
    fun `opens no placement from sign-in`() {
        val backStack: MutableList<NavKey> = mutableListOf(signIn)

        navigatorOf(backStack).openOnTab(Destination.Placement)

        assertEquals(listOf<NavKey>(signIn), backStack)
    }

    @Test
    fun `opens no placement while signing out`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.School)
        val navigator: Navigator = navigatorOf(backStack)
        navigator.signingOut()

        navigator.openOnTab(Destination.Placement)

        assertEquals(listOf(Destination.Today, Destination.School), backStack)
    }
}
