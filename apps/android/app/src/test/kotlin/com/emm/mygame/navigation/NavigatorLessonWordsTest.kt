package com.emm.mygame.navigation

import androidx.navigation3.runtime.NavKey
import com.emm.mygame.Destination
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.feature.shell.bar.Tab
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigatorLessonWordsTest : NavigatorFixture() {

    @Test
    fun `opens a lesson's words above Home`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home)

        navigatorOf(backStack).openLesson(firstLesson)

        assertEquals(listOf(Destination.Home, firstWords), backStack)
    }

    @Test
    fun `opens a lesson's words above Review`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home, Destination.ReviewTab)

        navigatorOf(backStack).openLesson(firstLesson)

        assertEquals(listOf(Destination.Home, Destination.ReviewTab, firstWords), backStack)
    }

    @Test
    fun `opens no lesson while signing out`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home)
        val navigator: Navigator = navigatorOf(backStack)
        navigator.signingOut()

        navigator.openLesson(firstLesson)

        assertEquals(listOf(Destination.Home), backStack)
    }

    @Test
    fun `opens a lesson's reviews in the place of its words`() {
        val backStack: MutableList<NavKey> = mutableListOf(
            Destination.Home,
            firstWords,
        )

        navigatorOf(backStack).openLessonReviews(firstLesson)

        assertEquals(listOf(Destination.Home, Destination.LessonReviews(firstLesson)), backStack)
    }

    @Test
    fun `opens no reviews of a lesson whose words are not shown`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home, firstWords)

        navigatorOf(backStack).openLessonReviews(secondLesson)

        assertEquals(listOf(Destination.Home, firstWords), backStack)
    }

    @Test
    fun `gives no screen's place to another while signing out`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home, Destination.Review)
        val navigator: Navigator = navigatorOf(backStack)
        navigator.signingOut()

        navigator.openInPlaceOf(left = Destination.Review, shown = firstWords)

        assertEquals(listOf(Destination.Home, Destination.Review), backStack)
    }

    @Test
    fun `goes back to Review from a lesson's words`() {
        val backStack: MutableList<NavKey> = mutableListOf(
            Destination.Home,
            firstWords,
        )

        navigatorOf(backStack).openTab(Tab.Review)

        assertEquals(listOf(Destination.Home, Destination.ReviewTab), backStack)
    }

    @Test
    fun `no way on from a lesson's words keeps them under the next screen`() {
        val waysOn: List<Navigator.() -> Unit> = listOf(
            { openLessonReviews(firstLesson) },
            { openAbove(Destination.Home, Destination.LessonsText(TextId("text-2"))) },
            { openOnTab(Destination.Placement) },
            { openReminder() },
            { openTab(Tab.Home) },
            { openMailedLink(Destination.ResetPassword(token = null)) },
            { signedOut(isSessionEnded = true) },
        )

        val keptUnder: List<Boolean> = waysOn.map { goOn: Navigator.() -> Unit ->
            val backStack: MutableList<NavKey> = mutableListOf(Destination.Home, firstWords)
            navigatorOf(backStack).goOn()
            firstWords in backStack.dropLast(1)
        }

        assertEquals(waysOn.map { false }, keptUnder)
    }

    @Test
    fun `returns to Home from a lesson's words`() {
        val backStack: MutableList<NavKey> = mutableListOf(
            Destination.Home,
            Destination.ReviewTab,
            firstWords,
        )

        navigatorOf(backStack).openTab(Tab.Home)

        assertEquals(listOf<NavKey>(Destination.Home), backStack)
    }
}
