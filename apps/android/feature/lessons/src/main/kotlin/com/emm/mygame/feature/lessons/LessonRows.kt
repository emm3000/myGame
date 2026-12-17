package com.emm.mygame.feature.lessons

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import com.emm.mygame.core.designsystem.frame.MyGameHairline
import com.emm.mygame.core.designsystem.navigation.MyGameNavRow
import com.emm.mygame.core.designsystem.text.MyGameSectionTitle
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.text.MyGameTitleLine
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.overview.PathCounts
import com.emm.mygame.core.ui.PlayerCopy
import com.emm.mygame.core.ui.LessonPath
import com.emm.mygame.core.ui.LessonPathSteps
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.rememberPlayerCopy

internal const val LESSON_ROW: String = "lesson_row"

internal const val LESSON_SIZE_LABEL: String = "lesson_size_label"

@Composable
internal fun LessonRows(
    content: LessonsUiState.Content,
    onIntent: (LessonsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cards: List<LessonsUiState.LessonCard> = content.lessons.filter { card: LessonsUiState.LessonCard ->
        card.lesson != content.shown?.lesson
    }
    if (cards.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step1), modifier = modifier) {
        MyGameSectionTitle(label = chromeResource(R.string.lessons_lessons))
        cards.forEach { card: LessonsUiState.LessonCard -> LessonRow(card = card, onIntent = onIntent) }
    }
}

@Composable
private fun LessonRow(
    card: LessonsUiState.LessonCard,
    onIntent: (LessonsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().semantics { testTag = LESSON_ROW }) {
        if (card.isStudied) {
            StudiedLesson(card = card)
            StudiedLessonPath(path = card.path, modifier = Modifier.padding(bottom = MyGameSpacing.step3))
            MyGameHairline()
        } else {
            LessonTarget(card = card, onIntent = onIntent)
        }
    }
}

@Composable
private fun StudiedLessonPath(path: PathCounts, modifier: Modifier = Modifier) {
    if (path.held == 0) return
    val copy: PlayerCopy = rememberPlayerCopy()
    LessonPath(
        steps = LessonPathSteps(
            studied = copy.pathStepOf(R.string.lessons_path_studied, path.held, path.held),
            read = copy.pathStepOf(R.string.lessons_path_read, path.read, path.held),
            reviewed = copy.pathStepOf(R.string.lessons_path_reviewed, path.reviewed, path.held),
            learned = copy.pathStepOf(R.string.lessons_path_learned, path.learned, path.held),
        ),
        modifier = modifier,
    )
}

private fun PlayerCopy.pathStepOf(@StringRes label: Int, count: Int, total: Int): LessonPathSteps.Step =
    LessonPathSteps.Step(
        label = chrome(label),
        count = chrome(R.string.lessons_path_count, "count" to count.toString(), "total" to total.toString()),
    )

@Composable
private fun LessonTarget(
    card: LessonsUiState.LessonCard,
    onIntent: (LessonsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val copy: PlayerCopy = rememberPlayerCopy()
    MyGameNavRow(
        title = copy.lessonTitleOf(card.number),
        status = null,
        body = englishTextOf(card.theme),
        caption = copy.wordsLineOf(card),
        captionTag = LESSON_SIZE_LABEL,
        onClick = { onIntent(LessonsIntent.LessonSelected(card.lesson)) },
        modifier = modifier,
    )
}

@Composable
private fun StudiedLesson(card: LessonsUiState.LessonCard, modifier: Modifier = Modifier) {
    val copy: PlayerCopy = rememberPlayerCopy()
    Column(
        verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step1),
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { }
            .padding(vertical = MyGameSpacing.step3),
    ) {
        MyGameTitleLine(title = copy.lessonTitleOf(card.number), status = copy.chrome(R.string.lessons_lesson_studied))
        MyGameText(text = englishTextOf(card.theme), style = MyGameTypography.body, color = MyGameTheme.colors.ink)
        MyGameText(
            label = copy.wordsLineOf(card),
            style = MyGameTypography.caption,
            color = MyGameTheme.colors.inkMuted,
            modifier = Modifier.semantics { testTag = LESSON_SIZE_LABEL },
        )
    }
}
