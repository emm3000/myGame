package com.emm.mygame.feature.lessons

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.performScrollToNode
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.feature.lessons.words.LessonVisit
import kotlin.time.Duration

internal class PathScreenFixture(private val composeRule: ComposeContentTestRule) {

    val intents: MutableList<LessonsIntent> = mutableListOf()

    val visits: MutableList<LessonVisit.OfLesson> = mutableListOf()

    val opened: MutableList<String> = mutableListOf()

    private var state: LessonsUiState by mutableStateOf(LessonsUiState.Loading)

    private var placement: (@Composable () -> Unit)? by mutableStateOf(null)

    fun offer(placement: (@Composable () -> Unit)?) {
        this.placement = placement
        composeRule.waitForIdle()
    }

    fun show(
        read: LearnerSnapshot,
        language: CopyLanguage? = null,
        placement: (@Composable () -> Unit)? = null,
    ) {
        this.placement = placement
        state = read.contentAt(readInstant, gap = Duration.ZERO, taps = LessonsTaps.none)
        composeRule.setContent {
            ProvideCopyLanguage(language = language) {
                MyGameTheme {
                    LessonsScreen(
                        state = state,
                        onIntent = ::answer,
                        onLessonOpen = { visit: LessonVisit.OfLesson -> visits += visit },
                        onTextOpen = { text: TextId -> opened += text.value },
                        onReviewsOpen = { opened += "reviews" },
                        placement = this.placement,
                    )
                }
            }
        }
    }

    private fun answer(intent: LessonsIntent) {
        intents += intent
        if (intent !is LessonsIntent.NodeTapped) return
        val content: LessonsUiState.Content = state as LessonsUiState.Content
        state = content.copy(place = content.place.withTapped(intent.node))
    }

    fun place(topic: LearnerSnapshot.Topic, card: PathNodeId?) {
        val content: LessonsUiState.Content = state as LessonsUiState.Content
        state = content.copy(place = content.place.copy(topic = topic, card = card))
        composeRule.waitForIdle()
    }

    fun openCard(card: PathNodeId) {
        place((state as LessonsUiState.Content).place.topic, card)
    }

    fun node(title: String): SemanticsNodeInteraction {
        val isNode: SemanticsMatcher = hasText(title) and isPathNode
        composeRule.onNode(hasTestTag(PATH_LIST)).performScrollToNode(isNode)
        return composeRule.onNode(isNode)
    }

    fun inList(matcher: SemanticsMatcher): SemanticsNodeInteraction {
        composeRule.onNode(hasTestTag(PATH_LIST)).performScrollToNode(matcher)
        return composeRule.onNode(matcher)
    }

    private companion object {
        val isPathNode: SemanticsMatcher = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button) and
            (
                SemanticsMatcher.keyIsDefined(SemanticsActions.Expand) or
                    SemanticsMatcher.keyIsDefined(SemanticsActions.Collapse)
                )
    }
}
