package com.emm.mygame.navigation

import androidx.compose.ui.test.performClick
import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.ReviewsReadResult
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
        signedInReading(learnerRead = wordsToRead)

        link("Leer las palabras").performClick()

        waitForLine("I drink water.")
    }

    @Test
    fun `opens the lesson's reviews from its last sentence`() {
        onTheFirstLesson()
        wayOn("Ahora dilas en voz alta").performClick()
        wayOn("Ya la dije. Mostrarla").performClick()
        learning.answerRead(noReviews)

        wayOn("Empezar los repasos").performClick()

        waitForLine("No tienes nada que repasar ahora en esta lección.")
    }
}
