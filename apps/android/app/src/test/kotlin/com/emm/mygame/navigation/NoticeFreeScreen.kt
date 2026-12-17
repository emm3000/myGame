package com.emm.mygame.navigation

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import com.emm.mygame.Destination
import com.emm.mygame.core.designsystem.navigation.NAVIGATION_BAR
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId

private val headerLinkToReview: SemanticsMatcher =
    hasText("Repaso").and(hasClickAction()).and(!hasAnyAncestor(hasTestTag(NAVIGATION_BAR)))

enum class NoticeFreeScreen(val stack: List<Destination>, val shown: SemanticsMatcher) {
    Home(listOf(Destination.Home), hasText("Inicio").and(isHeading())),
    Review(listOf(Destination.Home, Destination.ReviewTab), hasText("Repaso").and(isHeading())),
    Me(listOf(Destination.Home, Destination.Me), hasText("Yo").and(isHeading())),
    Text(
        listOf(Destination.Home, Destination.ReviewTab, Destination.LessonsText(TextId("text-1"))),
        headerLinkToReview,
    ),
    Lesson(
        listOf(Destination.Home, Destination.ReviewTab, Destination.LessonWords(LessonId("lesson-1"))),
        hasText("I drink water."),
    ),
}
