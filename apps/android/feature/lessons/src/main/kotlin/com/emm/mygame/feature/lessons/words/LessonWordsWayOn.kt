package com.emm.mygame.feature.lessons.words

import androidx.compose.runtime.Composable
import com.emm.mygame.core.designsystem.navigation.MyGameWayOn
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedLabel
import com.emm.mygame.feature.lessons.R

@Composable
internal fun LessonWordsWayOn(
    state: LessonWordsUiState,
    onIntent: (LessonWordsIntent) -> Unit,
    onReviewsOpen: () -> Unit,
    onClose: () -> Unit,
) {
    when (state) {
        LessonWordsUiState.Loading, LessonWordsUiState.Failed -> Unit
        LessonWordsUiState.NothingToRead -> WayOn(label = fixedLabel(R.string.lessons_continue), onClick = onClose)
        is LessonWordsUiState.Reading -> ReadingWayOn(reading = state, onIntent = onIntent)
        is LessonWordsUiState.OutLoud ->
            OutLoudWayOn(outLoud = state, onIntent = onIntent, onReviewsOpen = onReviewsOpen)
    }
}

@Composable
private fun ReadingWayOn(reading: LessonWordsUiState.Reading, onIntent: (LessonWordsIntent) -> Unit) {
    if (!reading.isLastWord) return NextWordWayOn(onIntent = onIntent)
    WayOn(label = fixedLabel(R.string.lessons_lesson_aloud)) { onIntent(LessonWordsIntent.OutLoudTapped) }
}

@Composable
private fun OutLoudWayOn(
    outLoud: LessonWordsUiState.OutLoud,
    onIntent: (LessonWordsIntent) -> Unit,
    onReviewsOpen: () -> Unit,
) {
    when {
        !outLoud.isSentenceShown ->
            WayOn(label = fixedLabel(R.string.lessons_aloud_show)) { onIntent(LessonWordsIntent.SaidTapped) }
        outLoud.isLastWord ->
            WayOn(label = chromeResource(R.string.lessons_start_reviews), onClick = onReviewsOpen)
        else -> NextWordWayOn(onIntent = onIntent)
    }
}

@Composable
private fun NextWordWayOn(onIntent: (LessonWordsIntent) -> Unit) {
    WayOn(label = chromeResource(R.string.lessons_lesson_word_next)) { onIntent(LessonWordsIntent.NextWordTapped) }
}

@Composable
private fun WayOn(label: MyGameLabel, onClick: () -> Unit) {
    MyGameWayOn(
        label = label,
        isBusy = false,
        busyDescription = chromeResource(R.string.lessons_waiting),
        onClick = onClick,
    )
}
