package com.emm.mygame.navigation

import androidx.compose.ui.test.performClick
import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.ReviewsReadResult
import com.emm.mygame.core.model.town.TownReadResult
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ScreenOpeningNavigationTest : AppNavigationFixture() {

    @Test
    fun `opens the unread lesson's words from Today's first card`() {
        learning.answerRead(
            ReviewsReadResult.Read(
                DueReviews(due = emptyList(), readFirst = listOf(firstLesson), nextDueAt = null, readAt = readAt),
            ),
        )
        signedInReading(TownReadResult.Read(playedTown()), learnerRead = wordsToRead)

        link("Leer las palabras").performClick()

        waitForLine("I drink water.")
    }

    @Test
    fun `opens the next lesson of the walk`() {
        onTheFirstLessonOfTheWalk(secondReadings = listOf(townToRead))

        wayOn("Siguiente lección").performClick()

        waitForLine("We live in a town.")
    }

    @Test
    fun `opens the reviews at the end of the walk`() {
        onTheFirstLessonOfTheWalk(secondReadings = listOf(townToRead))
        wayOn("Siguiente lección").performClick()
        waitForLine("We live in a town.")
        learning.answerRead(noReviews)

        wayOn("Empezar los repasos").performClick()

        waitForLine("Aún no tienes palabras que repasar.")
    }

    @Test
    fun `returns to the town from a walk's lesson with nothing to read`() {
        onTheFirstLessonOfTheWalk(secondReadings = emptyList())
        wayOn("Siguiente lección").performClick()
        waitForLine("Ahora no hay palabras para leer.")

        wayOn("Continuar").performClick()

        waitForLine(TOWN_HEADER)
    }
}
