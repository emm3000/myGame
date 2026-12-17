package com.emm.mygame.navigation

import androidx.navigation3.runtime.NavKey
import com.emm.mygame.Destination
import com.emm.mygame.feature.shell.bar.Tab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NavigatorTabTest : NavigatorFixture() {

    @Test
    fun `a tab change cuts the stack to Home and adds the tab's root`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home, Destination.ReviewTab, courseText)

        navigatorOf(backStack).openTab(Tab.Me)

        assertEquals(listOf(Destination.Home, Destination.Me), backStack)
    }

    @Test
    fun `the Home tab cuts the stack to Home alone`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home, Destination.Me)

        navigatorOf(backStack).openTab(Tab.Home)

        assertEquals(listOf<NavKey>(Destination.Home), backStack)
    }

    @Test
    fun `the open tab's own button returns to its root`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home, Destination.ReviewTab, courseText)

        navigatorOf(backStack).openTab(Tab.Review)

        assertEquals(listOf(Destination.Home, Destination.ReviewTab), backStack)
    }

    @Test
    fun `a tab change closes Settings`() {
        val backStack: MutableList<NavKey> =
            mutableListOf(Destination.Home, Destination.Me, Destination.Settings)

        navigatorOf(backStack).openTab(Tab.Review)

        assertEquals(listOf(Destination.Home, Destination.ReviewTab), backStack)
    }

    @Test
    fun `back on a tab's root shows Home`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home, Destination.Me)

        navigatorOf(backStack).back()

        assertEquals(listOf<NavKey>(Destination.Home), backStack)
    }

    @Test
    fun `back on Home keeps Home for the system to leave the game`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home)

        navigatorOf(backStack).back()

        assertEquals(listOf<NavKey>(Destination.Home), backStack)
    }

    @Test
    fun `a task screen opens above what opened it`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home)

        navigatorOf(backStack).openLesson(firstLesson)

        assertEquals(listOf(Destination.Home, firstWords), backStack)
    }

    @Test
    fun `the open tab is read from the stack`() {
        assertEquals(Tab.Review, listOf(Destination.Home, Destination.ReviewTab, courseText).openTab())
        assertEquals(Tab.Home, listOf<NavKey>(Destination.Home).openTab())
        assertEquals(Tab.Me, listOf(Destination.Home, Destination.Me).openTab())
        assertEquals(Tab.Me, listOf(Destination.Home, Destination.Me, Destination.Settings).openTab())
    }

    @Test
    fun `a task screen draws no bar`() {
        assertNull(listOf(Destination.Home, firstWords).openTab())
        assertNull(listOf(Destination.Home, Destination.ReviewTab, Destination.Review).openTab())
        assertNull(listOf(Destination.Home, Destination.Placement).openTab())
    }

    @Test
    fun `changes no tab while signing out`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home)
        val navigator: Navigator = navigatorOf(backStack)
        navigator.signingOut()

        navigator.openTab(Tab.Me)

        assertEquals(listOf<NavKey>(Destination.Home), backStack)
    }

    @Test
    fun `signing in shows Home`() {
        val backStack: MutableList<NavKey> = mutableListOf(signIn)

        navigatorOf(backStack).signedIn()

        assertEquals(listOf<NavKey>(Destination.Home), backStack)
    }
}
