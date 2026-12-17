package com.emm.mygame.feature.lessons

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.emm.mygame.core.designsystem.control.MyGameGoOutlinedButton
import com.emm.mygame.core.designsystem.frame.MyGameSunkenCard
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.text.formatQuantity
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.ui.PlayerCopy
import com.emm.mygame.core.ui.rememberPlayerCopy
import com.emm.mygame.core.ui.titledFinishLabelOf

internal const val REVIEWS_ROW: String = "reviews_row"

@Composable
internal fun ReviewsRow(
    line: LessonsUiState.ReviewsLine,
    onLessonOpen: (LessonId) -> Unit,
    onReviewsOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MyGameSunkenCard(modifier = modifier.testTag(REVIEWS_ROW)) {
        when (line) {
            is LessonsUiState.ReviewsLine.Due -> DueRow(
                line = line,
                onOpen = { line.readFirst?.let(onLessonOpen) ?: onReviewsOpen() },
            )
            is LessonsUiState.ReviewsLine.NoneDue -> NoneDueRow(line = line)
        }
    }
}

@Composable
private fun NoneDueRow(line: LessonsUiState.ReviewsLine.NoneDue, modifier: Modifier = Modifier) {
    val copy: PlayerCopy = rememberPlayerCopy()
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step1), modifier = modifier) {
        MyGameText(
            label = copy.chrome(R.string.lessons_no_reviews_due),
            style = MyGameTypography.heading,
            color = MyGameTheme.colors.ink,
        )
        line.nextReview?.let { next: LessonsUiState.NextReview ->
            MyGameText(
                label = copy.chrome {
                    titledFinishLabelOf(R.string.lessons_next_review, next.remaining, next.at, lessonsDurationCopy)
                },
                style = MyGameTypography.body,
                color = MyGameTheme.colors.inkMuted,
            )
        }
    }
}

@Composable
private fun DueRow(line: LessonsUiState.ReviewsLine.Due, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val copy: PlayerCopy = rememberPlayerCopy()
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step2), modifier = modifier) {
        MyGameText(
            label = copy.chrome(R.string.lessons_reviews_due, "count" to formatQuantity(line.count.toLong())),
            style = MyGameTypography.heading,
            color = MyGameTheme.colors.ink,
        )
        MyGameGoOutlinedButton(
            label = copy.wayInOf(line),
            isBusy = false,
            busyDescription = copy.chrome(R.string.lessons_waiting),
            onClick = onOpen,
        )
    }
}

private fun PlayerCopy.wayInOf(line: LessonsUiState.ReviewsLine.Due): MyGameLabel =
    if (line.readFirst == null) chrome(R.string.lessons_start_reviews) else chrome(R.string.lessons_lesson_read_words)
