package com.emm.mygame.feature.lessons

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import com.emm.mygame.core.designsystem.navigation.MyGamePathLine
import com.emm.mygame.core.designsystem.navigation.MyGamePathTurn
import com.emm.mygame.core.designsystem.navigation.pathTurnOf
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.feature.lessons.words.LessonVisit

internal const val PATH_LIST: String = "path_list"

@Composable
internal fun LessonsPath(
    content: LessonsUiState.Content,
    onIntent: (LessonsIntent) -> Unit,
    onLessonOpen: (LessonVisit.OfLesson) -> Unit,
    onTextOpen: (TextId) -> Unit,
    onReviewsOpen: () -> Unit,
    header: @Composable () -> Unit,
    placement: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTopScrolled: Boolean = isShortOfRoom()
    val nodes: List<PathNode> = content.openPath.nodes
    val list: LazyListState = key(content.place.topic, content.place.openedOn) {
        rememberLazyListState(initialFirstVisibleItemIndex = content.firstItemShown(isTopScrolled))
    }
    val openNode: BringIntoViewRequester = key(content.place.topic, content.place.openedOn) {
        rememberRevealOnTap(content.place.card)
    }
    Column(modifier = modifier.fillMaxSize()) {
        TopicNames(content = content, onIntent = onIntent)
        if (!isTopScrolled) TopicCount(path = content.openPath, modifier = Modifier.padding(top = MyGameSpacing.step2))
        LazyColumn(
            state = list,
            contentPadding = PaddingValues(top = MyGameSpacing.step4, bottom = MyGameSpacing.step8),
            modifier = Modifier.fillMaxSize().testTag(PATH_LIST),
        ) {
            item(key = PATH_LEAD) {
                if (isTopScrolled) {
                    header()
                    TopicCount(path = content.openPath, modifier = Modifier.padding(bottom = MyGameSpacing.step4))
                }
                PathLead(content = content, onIntent = onIntent, onTextOpen = onTextOpen, placement = placement)
            }
            itemsIndexed(nodes, key = { _: Int, node: PathNode -> node.id.toString() }) { index: Int, node: PathNode ->
                if (index > 0) MyGamePathLine(from = pathTurnOf(index - 1), to = pathTurnOf(index))
                PathStop(
                    node = node,
                    turn = pathTurnOf(index),
                    openNode = openNode.takeIf { node.id == content.place.card },
                    content = content,
                    onIntent = onIntent,
                ) {
                    PathNodeCard(
                        node = node,
                        content = content,
                        onIntent = onIntent,
                        onLessonOpen = onLessonOpen,
                        onTextOpen = onTextOpen,
                        onReviewsOpen = onReviewsOpen,
                        modifier = Modifier.padding(vertical = MyGameSpacing.step2),
                    )
                }
            }
        }
    }
}

@Composable
private fun PathStop(
    node: PathNode,
    turn: MyGamePathTurn,
    openNode: BringIntoViewRequester?,
    content: LessonsUiState.Content,
    onIntent: (LessonsIntent) -> Unit,
    modifier: Modifier = Modifier,
    card: @Composable () -> Unit,
) {
    Column(modifier = if (openNode == null) modifier else modifier.bringIntoViewRequester(openNode)) {
        PathNodeRow(node = node, turn = turn, content = content, onIntent = onIntent)
        if (openNode != null) card()
    }
}

private fun LessonsUiState.Content.firstItemShown(isTopScrolled: Boolean): Int {
    val nowIndex: Int = openPath.nodes.indexOfFirst { node: PathNode -> node.id == now }
    return if (isTopScrolled && !isNowTheFirstLesson) nowIndex + 1 else nowIndex.coerceAtLeast(0)
}

private val LessonsUiState.Content.isNowTheFirstLesson: Boolean
    get() = openPath.nodes.any { node: PathNode -> node is PathNode.Lesson && node.number == 1 && node.id == now }

private const val PATH_LEAD: String = "path_lead"

@Composable
private fun PathLead(
    content: LessonsUiState.Content,
    onIntent: (LessonsIntent) -> Unit,
    onTextOpen: (TextId) -> Unit,
    placement: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step4),
        modifier = modifier.gapBelowWhenDrawn(MyGameSpacing.step4).fillMaxWidth(),
    ) {
        placement()
        content.nowElsewhere?.let { now: PathNode -> WayToNow(now = now, onIntent = onIntent) }
        content.caughtUp?.let { caughtUp: LessonsUiState.CaughtUp ->
            CaughtUpCard(caughtUp = caughtUp, onTextOpen = onTextOpen)
        }
    }
}

private fun Modifier.gapBelowWhenDrawn(gap: Dp): Modifier =
    layout { measurable: Measurable, constraints: Constraints ->
        val placeable: Placeable = measurable.measure(constraints)
        val below: Int = if (placeable.height == 0) 0 else gap.roundToPx()
        layout(placeable.width, placeable.height + below) { placeable.place(0, 0) }
    }
