package com.emm.mygame.feature.lessons.words

import androidx.compose.runtime.Composable
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.feature.lessons.R

@Composable
internal fun wayOnLabelOf(wayOn: LessonWordsUiState.WayOn): MyGameLabel = when (wayOn) {
    is LessonWordsUiState.WayOn.Lesson -> chromeResource(R.string.lessons_lesson_next)
    LessonWordsUiState.WayOn.Reviews -> chromeResource(R.string.lessons_start_reviews)
}
