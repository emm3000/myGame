package com.emm.mygame.feature.lessons

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.ui.PlayerCopy
import com.emm.mygame.core.ui.rememberPlayerCopy
import com.emm.mygame.feature.lessons.words.LessonVisit

@Composable
internal fun LessonCard(
    node: PathNode.Lesson,
    content: LessonsUiState.Content,
    onIntent: (LessonsIntent) -> Unit,
    onLessonOpen: (LessonVisit.OfLesson) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step3), modifier = modifier) {
        LessonWords(node = node)
        LessonParts()
        Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step2)) {
            CardButton(
                label = rememberPlayerCopy().actionLabelOf(node.action, node.number),
                isNow = node.id == content.now,
                isBusy = content.start == LessonsUiState.LessonRequestStatus.Waiting,
                onClick = {
                    when (node.action) {
                        LessonAction.Study -> onIntent(LessonsIntent.StudyTapped(node.lesson))
                        LessonAction.GoOn -> onLessonOpen(LessonVisit.Study(node.lesson))
                        LessonAction.StudyAgain ->
                            onLessonOpen(LessonVisit.Again(node.lesson, number = node.number, theme = node.theme))
                    }
                },
            )
            LessonStartAnswer(lesson = node.lesson, start = content.start)
        }
    }
}

@Composable
private fun LessonWords(node: PathNode.Lesson, modifier: Modifier = Modifier) {
    val copy: PlayerCopy = rememberPlayerCopy()
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step1), modifier = modifier) {
        MyGameText(
            label = copy.lessonTitleOf(node.number),
            style = MyGameTypography.heading,
            color = MyGameTheme.colors.ink,
            modifier = Modifier.semantics { heading() },
        )
        if (node.words.isNotEmpty()) {
            MyGameText(
                text = englishTextOf(node.words.joinToString(separator = ", ")),
                style = MyGameTypography.body,
                color = MyGameTheme.colors.ink,
            )
        }
        copy.keptWordsLineOf(node)?.let { line: MyGameLabel ->
            MyGameText(label = line, style = MyGameTypography.caption, color = MyGameTheme.colors.inkMuted)
        }
    }
}

@Composable
private fun LessonParts(modifier: Modifier = Modifier) {
    val copy: PlayerCopy = rememberPlayerCopy()
    val parts: List<MyGameLabel> = listOf(
        copy.chrome(R.string.lessons_part_words),
        MyGameLabel(text = copy.fixedCopy(R.string.lessons_part_aloud), translation = null),
        copy.chrome(R.string.lessons_part_review),
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(MyGameSpacing.step4), modifier = modifier) {
        parts.forEachIndexed { index: Int, part: MyGameLabel ->
            MyGameText(
                label = part.numbered(index + 1),
                style = MyGameTypography.caption,
                color = MyGameTheme.colors.inkMuted,
            )
        }
    }
}

private fun MyGameLabel.numbered(number: Int): MyGameLabel =
    MyGameLabel(text = "$number. $text", translation = translation)
