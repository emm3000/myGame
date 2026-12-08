package com.emm.mygame.navigation

import androidx.navigation3.runtime.NavKey
import com.emm.mygame.Destination
import com.emm.mygame.feature.shell.bar.Tab
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigatorLessonWordsTest : NavigatorFixture() {

    @Test
    fun `opens a lesson's words above the town`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Town)

        navigatorOf(backStack).openLesson(firstLesson, walked = emptyList())

        assertEquals(listOf(Destination.Today, Destination.Town, firstWords), backStack)
    }

    @Test
    fun `opens a lesson's words above Today`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today)

        navigatorOf(backStack).openLesson(firstLesson, walked = emptyList())

        assertEquals(listOf(Destination.Today, firstWords), backStack)
    }

    @Test
    fun `opens a lesson's words above the school`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Town, Destination.School)

        navigatorOf(backStack).openLesson(firstLesson, walked = emptyList())

        assertEquals(listOf(Destination.Today, Destination.Town, Destination.School, firstWords), backStack)
    }

    @Test
    fun `takes the place of the lesson it walks on from`() {
        val backStack: MutableList<NavKey> = mutableListOf(
            Destination.Today,
            firstWords,
        )

        navigatorOf(backStack).openLesson(secondLesson, walked = listOf(firstLesson))

        assertEquals(listOf(Destination.Today, secondWords), backStack)
    }

    @Test
    fun `takes the place of the reviews that stopped at a finished lesson`() {
        val backStack: MutableList<NavKey> = mutableListOf(
            Destination.Today,
            Destination.Town,
            Destination.School,
            Destination.Review,
        )

        navigatorOf(backStack).openLesson(firstLesson, walked = emptyList())

        assertEquals(listOf(Destination.Today, Destination.Town, Destination.School, firstWords), backStack)
    }

    @Test
    fun `opens no lesson while signing out`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today)
        val navigator: Navigator = navigatorOf(backStack)
        navigator.signingOut()

        navigator.openLesson(firstLesson, walked = emptyList())

        assertEquals(listOf(Destination.Today), backStack)
    }

    @Test
    fun `opens the reviews in the place of a lesson's words`() {
        val backStack: MutableList<NavKey> = mutableListOf(
            Destination.Today,
            firstWords,
        )

        navigatorOf(backStack).openReviews()

        assertEquals(listOf(Destination.Today, Destination.Review), backStack)
    }

    @Test
    fun `goes back to the school from a lesson's words`() {
        val backStack: MutableList<NavKey> = mutableListOf(
            Destination.Today,
            firstWords,
        )

        navigatorOf(backStack).openTab(Tab.Learn)

        assertEquals(listOf(Destination.Today, Destination.School), backStack)
    }

    @Test
    fun `no way on from a lesson's words keeps them under the next screen`() {
        val waysOn: List<Navigator.() -> Unit> = listOf(
            { openLesson(secondLesson, walked = listOf(firstLesson)) },
            { openReviews() },
            { openHoldoutCheck(firstBandEighthWeek.band, firstBandEighthWeek.week) },
            { openAbove(Destination.Today, Destination.News) },
            { openOnTab(Destination.Placement) },
            { openReminder() },
            { openTown() },
            { openTab(Tab.Today) },
            { openMailedLink(Destination.ResetPassword(token = null)) },
            { townUnnamed() },
            { signedOut(isSessionEnded = true) },
        )

        val keptUnder: List<Boolean> = waysOn.map { goOn: Navigator.() -> Unit ->
            val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, firstWords)
            navigatorOf(backStack).goOn()
            firstWords in backStack.dropLast(1)
        }

        assertEquals(waysOn.map { false }, keptUnder)
    }

    @Test
    fun `returns to the town from a lesson's words`() {
        val backStack: MutableList<NavKey> = mutableListOf(
            Destination.Today,
            Destination.Town,
            Destination.School,
            firstWords,
        )

        navigatorOf(backStack).openTown()

        assertEquals(listOf(Destination.Today, Destination.Town), backStack)
    }
}
