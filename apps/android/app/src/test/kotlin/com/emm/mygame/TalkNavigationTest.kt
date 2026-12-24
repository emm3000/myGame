package com.emm.mygame

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.testing.reviewsStepOf
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TalkNavigationTest : SignedInScreenFixture() {

    private val onReview: List<Destination> = listOf(Destination.Home, Destination.ReviewTab)

    private fun openTalk() {
        showing(
            Destination.Home,
            Destination.ReviewTab,
            learnerRead = learnerOf(
                readAt,
                lessons = listOf(learnerLessonOf(firstLesson)),
                nextStep = reviewsStepOf(count = 3),
            ),
        )
        tap("Habla de tu trabajo")
        waitFor(hasText("Yesterday I worked on…"))
    }

    private fun tap(label: String) {
        val button: SemanticsMatcher = hasText(label) and hasClickAction()
        waitFor(button)
        composeRule.onNode(button).performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    private fun tapPinned(label: String) {
        val button: SemanticsMatcher = hasText(label, substring = true) and hasClickAction()
        waitFor(button)
        composeRule.onNode(button).performClick()
        composeRule.waitForIdle()
    }

    private fun keepTake() {
        tapPinned("Grabar")
        tapPinned("Detener")
    }

    private fun back() {
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    @Test
    fun `one tap from Review opens a talk above it, with nothing recording`() {
        openTalk()

        assertEquals(onReview + Destination.Talk, shownStack?.toList())
        assertEquals(0, recorder.takeCount)
    }

    @Test
    fun `closing a talk with no take returns to Review`() {
        openTalk()

        composeRule.onNode(hasContentDescription("Cerrar")).performClick()
        composeRule.waitForIdle()

        assertEquals(onReview, shownStack?.toList())
    }

    @Test
    fun `the system's back leaves a talk with no take at once`() {
        openTalk()

        back()

        assertEquals(onReview, shownStack?.toList())
    }

    @Test
    fun `the system's back asks after a kept take, and leaving deletes it`() {
        openTalk()
        keepTake()

        back()
        waitFor(hasText("¿Salir? Se borrará lo que grabaste."))
        val stackAsked: List<Any>? = shownStack?.toList()
        tapPinned("Salir")
        composeRule.waitUntil(WAIT_MILLIS) { recorder.heldTalkTakes.isEmpty() }

        assertEquals(listOf(onReview + Destination.Talk, onReview), listOf(stackAsked, shownStack?.toList()))
    }

    @Test
    fun `a talk said to its end counts one, returns to Review, reads no review or lesson and starts none`() {
        openTalk()
        val readsBefore: List<Int> = listOf(learning.readCount, lessonReadings.reads.size, learner.lessonStarts.size)

        repeat(TAKES) { keepTake() }
        tap("Listo")

        assertEquals(onReview, shownStack?.toList())
        assertEquals(2, recorder.heldKeptTakes.size)
        assertEquals(listOf(TalkTask.DailyUpdate), talks.finished.map { finished -> finished.first })
        assertEquals(
            readsBefore,
            listOf(learning.readCount, lessonReadings.reads.size, learner.lessonStarts.size),
        )
    }

    @Test
    fun `deleting both takes returns to Review and leaves the count`() {
        openTalk()
        repeat(TAKES) { keepTake() }

        tap("Borrar las dos")
        tap("Borrar")

        assertEquals(onReview, shownStack?.toList())
        assertEquals(0 to 1, recorder.heldKeptTakes.size to talks.finished.size)
    }

    private companion object {
        const val TAKES: Int = 3
    }
}
