package com.emm.mygame

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.lessons.LessonReading
import com.emm.mygame.core.model.learning.lessons.LessonReadingResult
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StudyAgainNavigationTest : SignedInScreenFixture() {

    private val secondLesson: LessonId = LessonId("lesson-2")

    private val firstStudied: LearnerSnapshot = learnerOf(
        readAt,
        lessons = listOf(
            learnerLessonOf(firstLesson).copy(theme = STUDIED_THEME, isStudied = true, enteringWordCount = 0),
            learnerLessonOf(secondLesson),
        ),
        nextStep = LearnerNextStep.LessonToStudy(secondLesson),
    )

    private val twoWords: LessonReadingResult = LessonReadingResult.Read(
        LessonReading(
            words = listOf(
                learnerWordOf(word = "home", gloss = "hogar", frame = HOME_FRAME),
                learnerWordOf(word = "water", gloss = "agua", frame = "I drink water."),
            ),
            keptCount = 3,
        ),
    )

    private val everyWordKept: LessonReadingResult =
        LessonReadingResult.Read(LessonReading(words = emptyList(), keptCount = 5))

    private fun wayOn(label: String): SemanticsMatcher =
        hasTestTag(INK_PILL).and(hasContentDescription(label, substring = true).or(hasText(label)))

    private fun tapWaysOn(vararg labels: String) {
        labels.forEach { label: String ->
            waitFor(wayOn(label))
            composeRule.onNode(wayOn(label)).performScrollTo().performClick()
            composeRule.waitForIdle()
        }
    }

    @Test
    fun `Study again walks the words, then Out loud, and ends on Home with no review dealt`() {
        lessonReadings.answerLesson(twoWords)
        showing(Destination.Home, learnerRead = firstStudied)
        waitFor(hasText(STUDIED_THEME))
        composeRule.onNode(hasText(STUDIED_THEME)).performClick()
        waitFor(hasText(STUDY_AGAIN))

        composeRule.onNode(hasText(STUDY_AGAIN)).performClick()
        waitFor(hasText(HOME_FRAME))
        tapWaysOn("Siguiente palabra", "Ahora dilas en voz alta")
        tapWaysOn("Ya la dije. Mostrarla", "Siguiente palabra", "Ya la dije. Mostrarla", "Ir a Inicio")

        waitFor(hasText(STUDY_AGAIN))
        assertEquals(listOf(Destination.Home), shownStack?.toList())
        assertEquals(listOf(0, 0), listOf(learning.readCount, learner.lessonStarts.size))
        composeRule.onNode(hasText(STUDY_AGAIN)).assertIsDisplayed()
    }

    @Test
    fun `a lesson studied again and rebuilt with its back stack sends only its own reads`() {
        lessonReadings.answerLesson(twoWords)
        showing(
            Destination.Home,
            Destination.StudyAgain(firstLesson, number = 1, theme = STUDIED_THEME),
            learnerRead = firstStudied,
        )

        waitFor(hasText(HOME_FRAME))

        assertEquals(listOf(listOf(firstLesson), 1), listOf(lessonReadings.reads, learner.readCount))
    }

    @Test
    fun `a lesson studied again with every word kept keeps its title when rebuilt with its back stack`() {
        lessonReadings.answerLesson(everyWordKept)
        showing(
            Destination.Home,
            Destination.StudyAgain(firstLesson, number = 1, theme = STUDIED_THEME),
            learnerRead = firstStudied,
        )

        waitFor(hasText("Estas palabras están cerca de su repaso"))

        composeRule.onNode(hasText("Lección 1")).assertIsDisplayed()
        composeRule.onNode(hasText(STUDIED_THEME)).assertIsDisplayed()
    }

    private companion object {
        const val STUDIED_THEME: String = "At home and at work"
        const val STUDY_AGAIN: String = "Estudiar otra vez"
        const val HOME_FRAME: String = "This is my home."
    }
}
