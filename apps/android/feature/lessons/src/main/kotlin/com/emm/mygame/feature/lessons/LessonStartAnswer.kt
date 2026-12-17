package com.emm.mygame.feature.lessons

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.control.MyGameInlineAlert
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.ui.PlayerCopy
import com.emm.mygame.core.ui.rememberPlayerCopy

@Composable
internal fun LessonStartAnswer(
    lesson: LessonId,
    start: LessonsUiState.LessonRequestStatus,
    modifier: Modifier = Modifier,
) {
    val copy: PlayerCopy = rememberPlayerCopy()
    val asked: LessonId? = when (start) {
        is LessonsUiState.LessonRequestStatus.Refused -> start.lesson
        is LessonsUiState.LessonRequestStatus.Unreachable -> start.lesson
        LessonsUiState.LessonRequestStatus.Idle, LessonsUiState.LessonRequestStatus.Waiting -> null
    }
    if (asked != lesson) return
    copy.requestAnswerOf(start)?.let { line: String -> MyGameInlineAlert(message = line, modifier = modifier) }
}
