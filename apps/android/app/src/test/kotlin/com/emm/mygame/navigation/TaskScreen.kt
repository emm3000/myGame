package com.emm.mygame.navigation

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import com.emm.mygame.Destination
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.WordId

private val backLink: SemanticsMatcher = hasText("Repaso").and(hasClickAction())

private val closeButton: SemanticsMatcher = hasContentDescription("Cerrar").and(hasClickAction())

enum class TaskScreen(val shown: Destination, val exit: SemanticsMatcher) {
    Placement(Destination.Placement, backLink),
    Reviews(Destination.Review, backLink),
    LessonWords(Destination.LessonWords(LessonId("lesson-1")), closeButton),
    LessonReviews(Destination.LessonReviews(LessonId("lesson-1")), closeButton),
    StudyAgain(Destination.StudyAgain(LessonId("lesson-1"), number = 1, theme = "A day at work"), closeButton),
    Practice(Destination.Practice, closeButton),
    PracticeMissed(Destination.PracticeMissed(listOf(WordId("lesson-1-1"))), closeButton),
}
