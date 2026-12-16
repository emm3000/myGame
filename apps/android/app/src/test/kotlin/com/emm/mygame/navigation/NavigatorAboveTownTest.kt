package com.emm.mygame.navigation

import androidx.navigation3.runtime.NavKey
import com.emm.mygame.Destination
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigatorAboveTownTest : NavigatorFixture() {

    @Test
    fun `stays on the town when the town tab is tapped`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Town)

        navigatorOf(backStack).openTown()

        assertEquals(listOf(Destination.Today, Destination.Town), backStack)
    }

    @Test
    fun `opens a place above the town`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Town)

        navigatorOf(backStack).openAbove(Destination.Town, farm)

        assertEquals(listOf(Destination.Today, Destination.Town, farm), backStack)
    }

    @Test
    fun `returns to the town on back from a place`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Town, farm)

        navigatorOf(backStack).back()

        assertEquals(listOf(Destination.Today, Destination.Town), backStack)
    }

    @Test
    fun `returns to the town on its tab from a place`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Town, farm)

        navigatorOf(backStack).openTown()

        assertEquals(listOf(Destination.Today, Destination.Town), backStack)
    }

    @Test
    fun `opens a place from the screen that asked for it only`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.School)

        navigatorOf(backStack).openAbove(Destination.Town, farm)

        assertEquals(listOf(Destination.Today, Destination.School), backStack)
    }

    @Test
    fun `opens no place while signing out`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Town)
        val navigator: Navigator = navigatorOf(backStack)
        navigator.signingOut()

        navigator.openAbove(Destination.Town, farm)

        assertEquals(listOf(Destination.Today, Destination.Town), backStack)
    }

    @Test
    fun `opens the placement above the town`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Town)

        navigatorOf(backStack).openOnTab(Destination.Placement)

        assertEquals(listOf(Destination.Today, Destination.Town, Destination.Placement), backStack)
    }

    @Test
    fun `returns to the town from the placement`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Town, Destination.Placement)

        navigatorOf(backStack).openTown()

        assertEquals(listOf(Destination.Today, Destination.Town), backStack)
    }

    @Test
    fun `opens no placement from sign-in`() {
        val backStack: MutableList<NavKey> = mutableListOf(signIn)

        navigatorOf(backStack).openOnTab(Destination.Placement)

        assertEquals(listOf<NavKey>(signIn), backStack)
    }

    @Test
    fun `opens no placement while signing out`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Town)
        val navigator: Navigator = navigatorOf(backStack)
        navigator.signingOut()

        navigator.openOnTab(Destination.Placement)

        assertEquals(listOf(Destination.Today, Destination.Town), backStack)
    }
}
