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
    fun `opens a text above the lessons`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Lessons)

        navigatorOf(backStack).openAbove(Destination.Lessons, courseText)

        assertEquals(listOf(Destination.Today, Destination.Lessons, courseText), backStack)
    }

    @Test
    fun `opens a text from the screen that asked for it only`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Settings)

        navigatorOf(backStack).openAbove(Destination.Lessons, courseText)

        assertEquals(listOf(Destination.Today, Destination.Settings), backStack)
    }

    @Test
    fun `opens no text while signing out`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Lessons)
        val navigator: Navigator = navigatorOf(backStack)
        navigator.signingOut()

        navigator.openAbove(Destination.Lessons, courseText)

        assertEquals(listOf(Destination.Today, Destination.Lessons), backStack)
    }

    @Test
    fun `returns to the lessons on back from a text`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Lessons, courseText)

        navigatorOf(backStack).back()

        assertEquals(listOf(Destination.Today, Destination.Lessons), backStack)
    }

    @Test
    fun `keeps one text on a double tap`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Lessons)
        val navigator: Navigator = navigatorOf(backStack)

        navigator.openAbove(Destination.Lessons, courseText)
        navigator.openAbove(Destination.Lessons, courseText)

        assertEquals(listOf(Destination.Today, Destination.Lessons, courseText), backStack)
    }

    @Test
    fun `returns to the lessons from a text`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Lessons, courseText)

        navigatorOf(backStack).openTab(Tab.Learn)

        assertEquals(listOf(Destination.Today, Destination.Lessons), backStack)
    }

    @Test
    fun `no way on from a text keeps it under the next screen`() {
        val lesson = LessonId("lesson-1")
        val waysOn: List<Navigator.() -> Unit> = listOf(
            { back() },
            { openLesson(lesson, walked = emptyList()) },
            { openReviews() },
            { openAbove(Destination.Lessons, Destination.LessonsText(TextId("text-2"))) },
            { openAbove(Destination.Today, Destination.LessonsText(TextId("text-2"))) },
            { openOnTab(Destination.Placement) },
            { openReminder() },
            { openTab(Tab.Learn) },
            { openMailedLink(Destination.ResetPassword(token = null)) },
            { signedOut(isSessionEnded = true) },
        )

        val keptUnder: List<Boolean> = waysOn.map { goOn: Navigator.() -> Unit ->
            val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Lessons, courseText)
            navigatorOf(backStack).goOn()
            courseText in backStack.dropLast(1)
        }

        assertEquals(waysOn.map { false }, keptUnder)
    }

    @Test
    fun `returns to Today from a text`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.Lessons, courseText)

        navigatorOf(backStack).openTab(Tab.Today)

        assertEquals(listOf<NavKey>(Destination.Today), backStack)
    }
}
