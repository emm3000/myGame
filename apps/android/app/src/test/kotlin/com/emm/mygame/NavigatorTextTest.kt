package com.emm.mygame

import androidx.navigation3.runtime.NavKey
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.feature.shell.bar.Tab
import com.emm.mygame.navigation.Navigator
import com.emm.mygame.navigation.navigatorOf
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigatorTextTest {

    private val courseText: Destination.LessonsText = Destination.LessonsText(TextId("text-1"))

    @Test
    fun `opens a text above Review`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home, Destination.ReviewTab)

        navigatorOf(backStack).openAbove(Destination.ReviewTab, courseText)

        assertEquals(listOf(Destination.Home, Destination.ReviewTab, courseText), backStack)
    }

    @Test
    fun `opens a text from the screen that asked for it only`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home, Destination.Settings)

        navigatorOf(backStack).openAbove(Destination.ReviewTab, courseText)

        assertEquals(listOf(Destination.Home, Destination.Settings), backStack)
    }

    @Test
    fun `opens no text while signing out`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home, Destination.ReviewTab)
        val navigator: Navigator = navigatorOf(backStack)
        navigator.signingOut()

        navigator.openAbove(Destination.ReviewTab, courseText)

        assertEquals(listOf(Destination.Home, Destination.ReviewTab), backStack)
    }

    @Test
    fun `returns to Review on back from a text`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home, Destination.ReviewTab, courseText)

        navigatorOf(backStack).back()

        assertEquals(listOf(Destination.Home, Destination.ReviewTab), backStack)
    }

    @Test
    fun `keeps one text on a double tap`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home, Destination.ReviewTab)
        val navigator: Navigator = navigatorOf(backStack)

        navigator.openAbove(Destination.ReviewTab, courseText)
        navigator.openAbove(Destination.ReviewTab, courseText)

        assertEquals(listOf(Destination.Home, Destination.ReviewTab, courseText), backStack)
    }

    @Test
    fun `returns to Review from a text`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home, Destination.ReviewTab, courseText)

        navigatorOf(backStack).openTab(Tab.Review)

        assertEquals(listOf(Destination.Home, Destination.ReviewTab), backStack)
    }

    @Test
    fun `no way on from a text keeps it under the next screen`() {
        val lesson = LessonId("lesson-1")
        val waysOn: List<Navigator.() -> Unit> = listOf(
            { back() },
            { openLesson(lesson) },
            { openReviews() },
            { openAbove(Destination.ReviewTab, Destination.LessonsText(TextId("text-2"))) },
            { openAbove(Destination.Home, Destination.LessonsText(TextId("text-2"))) },
            { openOnTab(Destination.Placement) },
            { openReminder() },
            { openTab(Tab.Review) },
            { openMailedLink(Destination.ResetPassword(token = null)) },
            { signedOut(isSessionEnded = true) },
        )

        val keptUnder: List<Boolean> = waysOn.map { goOn: Navigator.() -> Unit ->
            val backStack: MutableList<NavKey> = mutableListOf(Destination.Home, Destination.ReviewTab, courseText)
            navigatorOf(backStack).goOn()
            courseText in backStack.dropLast(1)
        }

        assertEquals(waysOn.map { false }, keptUnder)
    }

    @Test
    fun `returns to Home from a text`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Home, Destination.ReviewTab, courseText)

        navigatorOf(backStack).openTab(Tab.Home)

        assertEquals(listOf<NavKey>(Destination.Home), backStack)
    }
}
