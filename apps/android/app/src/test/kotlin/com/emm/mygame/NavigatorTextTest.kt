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

    private val courseText: Destination.SchoolText = Destination.SchoolText(TextId("text-1"))

    @Test
    fun `opens a text above the school`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.School)

        navigatorOf(backStack).openAbove(Destination.School, courseText)

        assertEquals(listOf(Destination.Today, Destination.School, courseText), backStack)
    }

    @Test
    fun `keeps one text on a double tap`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.School)
        val navigator: Navigator = navigatorOf(backStack)

        navigator.openAbove(Destination.School, courseText)
        navigator.openAbove(Destination.School, courseText)

        assertEquals(listOf(Destination.Today, Destination.School, courseText), backStack)
    }

    @Test
    fun `returns to the school from a text`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.School, courseText)

        navigatorOf(backStack).openTab(Tab.Learn)

        assertEquals(listOf(Destination.Today, Destination.School), backStack)
    }

    @Test
    fun `no way on from a text keeps it under the next screen`() {
        val lesson = LessonId("lesson-1")
        val waysOn: List<Navigator.() -> Unit> = listOf(
            { back() },
            { openLesson(lesson, walked = emptyList()) },
            { openReviews() },
            { openAbove(Destination.School, Destination.SchoolText(TextId("text-2"))) },
            { openAbove(Destination.Today, Destination.News) },
            { openOnTab(Destination.Placement) },
            { openReminder() },
            { openTown() },
            { openTab(Tab.Learn) },
            { openMailedLink(Destination.ResetPassword(token = null)) },
            { townUnnamed() },
            { signedOut(isSessionEnded = true) },
        )

        val keptUnder: List<Boolean> = waysOn.map { goOn: Navigator.() -> Unit ->
            val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.School, courseText)
            navigatorOf(backStack).goOn()
            courseText in backStack.dropLast(1)
        }

        assertEquals(waysOn.map { false }, keptUnder)
    }

    @Test
    fun `returns to the town from a text`() {
        val backStack: MutableList<NavKey> = mutableListOf(Destination.Today, Destination.School, courseText)

        navigatorOf(backStack).openTown()

        assertEquals(listOf(Destination.Today, Destination.Town), backStack)
    }
}
