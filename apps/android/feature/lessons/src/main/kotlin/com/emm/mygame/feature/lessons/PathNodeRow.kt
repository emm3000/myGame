package com.emm.mygame.feature.lessons

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import com.emm.mygame.core.designsystem.art.MyGameIcons
import com.emm.mygame.core.designsystem.navigation.MyGamePathMark
import com.emm.mygame.core.designsystem.navigation.MyGamePathNode
import com.emm.mygame.core.designsystem.navigation.MyGamePathStep
import com.emm.mygame.core.designsystem.navigation.MyGamePathTurn
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.text.formatQuantity
import com.emm.mygame.core.ui.PlayerCopy
import com.emm.mygame.core.ui.rememberPlayerCopy

@Composable
internal fun PathNodeRow(
    node: PathNode,
    turn: MyGamePathTurn,
    content: LessonsUiState.Content,
    onIntent: (LessonsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val copy: PlayerCopy = rememberPlayerCopy()
    val step: MyGamePathStep = stepOf(node, content.now)
    MyGamePathNode(
        title = copy.nodeTitleOf(node),
        mark = copy.markOf(node),
        step = step,
        turn = turn,
        isOpen = node.id == content.place.card,
        onClick = { onIntent(LessonsIntent.NodeTapped(node.id)) },
        stepLabel = copy.stepLabelOf(node, step),
        titleLineOf = { line: String -> if (node is PathNode.Reviews) AnnotatedString(line) else englishTextOf(line) },
        modifier = modifier,
    )
}

private fun stepOf(node: PathNode, now: PathNodeId?): MyGamePathStep = when {
    node.id == now -> MyGamePathStep.Now
    node is PathNode.Lesson && node.step == LessonStep.Done -> MyGamePathStep.Done
    else -> MyGamePathStep.Ahead
}

private fun PlayerCopy.nodeTitleOf(node: PathNode): MyGameLabel = when (node) {
    is PathNode.Lesson -> MyGameLabel(text = node.theme, translation = null)
    is PathNode.Reviews -> chrome(R.string.lessons_reviews_due, "count" to formatQuantity(node.count.toLong()))
    is PathNode.Text -> MyGameLabel(text = node.title, translation = null)
}

private fun PlayerCopy.markOf(node: PathNode): MyGamePathMark = when (node) {
    is PathNode.Lesson -> MyGamePathMark.Number(number = node.number, spoken = lessonTitleOf(node.number).spoken)
    is PathNode.Reviews -> MyGamePathMark.Symbol(icon = MyGameIcons.review, spoken = null)
    is PathNode.Text ->
        MyGamePathMark.Symbol(icon = MyGameIcons.learn, spoken = chrome(R.string.lessons_texts).spoken)
}

private fun PlayerCopy.stepLabelOf(node: PathNode, step: MyGamePathStep): String? = when (step) {
    MyGamePathStep.Done -> chrome(R.string.lessons_lesson_studied).spoken
    MyGamePathStep.Now -> chrome(R.string.lessons_step_now).spoken
    MyGamePathStep.Ahead -> if (node is PathNode.Lesson) chrome(R.string.lessons_step_not_studied).spoken else null
}
