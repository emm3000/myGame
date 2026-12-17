package com.emm.mygame.feature.lessons

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import com.emm.mygame.core.designsystem.control.MyGameGoOutlinedButton
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.theme.MyGameRadii
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.ui.PlayerCopy
import com.emm.mygame.core.ui.rememberPlayerCopy

internal const val SHOWN_LESSON_CARD: String = "shown_lesson_card"

@Composable
internal fun ShownLesson(
    card: LessonsUiState.LessonCard,
    start: LessonsUiState.LessonRequestStatus,
    onIntent: (LessonsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val copy: PlayerCopy = rememberPlayerCopy()
    Column(
        verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step4),
        modifier = modifier
            .fillMaxWidth()
            .testTag(SHOWN_LESSON_CARD)
            .background(MyGameTheme.colors.surfaceSunken, RoundedCornerShape(MyGameRadii.md))
            .padding(MyGameSpacing.step4),
    ) {
        LessonHeading(card = card)
        Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step2)) {
            MyGameGoOutlinedButton(
                label = copy.studyLabelOf(card),
                isBusy = start == LessonsUiState.LessonRequestStatus.Waiting,
                busyDescription = copy.chrome(R.string.lessons_waiting),
                onClick = { onIntent(LessonsIntent.StudyTapped(card.lesson)) },
            )
            LessonStartAnswer(lesson = card.lesson, start = start)
        }
    }
}

@Composable
private fun LessonHeading(card: LessonsUiState.LessonCard, modifier: Modifier = Modifier) {
    val copy: PlayerCopy = rememberPlayerCopy()
    Column(
        verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step3),
        modifier = modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        MyGameText(
            label = copy.lessonTitleOf(card.number),
            style = MyGameTypography.display,
            color = MyGameTheme.colors.ink,
            modifier = Modifier.semantics { heading() },
        )
        MyGameText(text = englishTextOf(card.theme), style = MyGameTypography.reading, color = MyGameTheme.colors.ink)
        MyGameText(
            label = copy.wordsLineOf(card),
            style = MyGameTypography.caption,
            color = MyGameTheme.colors.inkMuted,
            modifier = Modifier.semantics { testTag = LESSON_SIZE_LABEL },
        )
    }
}
