package com.emm.mygame

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w360dp-h640dp", fontScale = 2f)
class LessonWordsWayOnTest : SignedInScreenFixture() {

    private val homeWord: LearnerSnapshot.WordReading =
        learnerWordOf(word = "home", gloss = "hogar", frame = HOME_FRAME)

    private val waterWord: LearnerSnapshot.WordReading =
        learnerWordOf(word = "water", gloss = "agua", frame = WATER_FRAME)

    private val inScroll: SemanticsMatcher = hasAnyAncestor(hasScrollAction())

    private fun wayOn(label: String): SemanticsMatcher =
        hasTestTag(INK_PILL).and(hasContentDescription(label, substring = true).or(hasText(label)))

    private fun learnerReading(readings: List<LearnerSnapshot.WordReading>): LearnerSnapshot =
        learnerOf(readAt, lessons = listOf(learnerLessonOf(firstLesson, readings)))

    @Test
    fun `a lesson's words and its sentences draw their way on, and no dock is drawn`() {
        showing(
            Destination.Today,
            Destination.LessonWords(firstLesson),
            learnerRead = learnerReading(listOf(homeWord, waterWord)),
        )
        waitFor(hasText(HOME_FRAME))

        composeRule.onNode(wayOn(NEXT_WORD)).assert(inScroll).performScrollTo().performClick()
        waitFor(hasText(WATER_FRAME))

        listOf(OUT_LOUD, SHOW, NEXT_WORD, SHOW).forEach { label: String ->
            composeRule.onNode(wayOn(label)).assert(inScroll).performScrollTo().performClick()
            composeRule.waitForIdle()
        }

        composeRule.onNode(wayOn(START_REVIEWS)).assert(inScroll).performScrollTo().assertIsDisplayed()
        composeRule.onAllNodes(hasTestTag(INK_PILL).and(inScroll.not())).assertCountEquals(0)
    }

    @Test
    fun `the spent page's way on returns to the screen that opened the lesson's words`() {
        showing(
            Destination.Today,
            Destination.LessonWords(firstLesson),
            learnerRead = learnerReading(emptyList()),
        )
        waitFor(hasText(NOTHING_TO_READ))

        composeRule.onNode(wayOn(CONTINUE)).assert(inScroll).performScrollTo().performClick()

        composeRule.waitUntil(WAIT_MILLIS) { shownStack?.lastOrNull() == Destination.Today }
        assertEquals(listOf(Destination.Today), shownStack?.toList())
    }

    private companion object {
        const val HOME_FRAME: String = "This is my home."
        const val WATER_FRAME: String = "I drink water."
        const val NEXT_WORD: String = "Siguiente palabra"
        const val OUT_LOUD: String = "Ahora dilas en voz alta"
        const val SHOW: String = "Ya la dije. Mostrarla"
        const val START_REVIEWS: String = "Empezar los repasos"
        const val CONTINUE: String = "Continuar"
        const val NOTHING_TO_READ: String = "Ahora no hay palabras para leer."
    }
}
