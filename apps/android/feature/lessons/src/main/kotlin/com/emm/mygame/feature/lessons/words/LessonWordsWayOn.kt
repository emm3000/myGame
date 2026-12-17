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
    onWayOn: (LessonWordsUiState.WayOn) -> Unit,
    onDone: () -> Unit,
) {
    when (state) {
        LessonWordsUiState.Loading, LessonWordsUiState.Failed -> Unit
        LessonWordsUiState.NothingToRead -> WayBack(onDone = onDone)
        is LessonWordsUiState.Reading ->
            ReadingWayOn(reading = state, onIntent = onIntent, onWayOn = onWayOn)
    }
}

@Composable
private fun ReadingWayOn(
    reading: LessonWordsUiState.Reading,
    onIntent: (LessonWordsIntent) -> Unit,
    onWayOn: (LessonWordsUiState.WayOn) -> Unit,
) {
    val wayOn: LessonWordsUiState.WayOn = reading.wayOn
    if (reading.isLastWord) return WordsWayOn(label = wayOnLabelOf(wayOn)) { onWayOn(wayOn) }
    WordsWayOn(label = chromeResource(R.string.lessons_lesson_word_next)) { onIntent(LessonWordsIntent.NextWordTapped) }
}

@Composable
private fun WayBack(onDone: () -> Unit) {
    MyGameWayOn(
        label = fixedLabel(R.string.lessons_continue),
        isBusy = false,
        busyDescription = chromeResource(R.string.lessons_waiting),
        onClick = onDone,
    )
}

@Composable
private fun WordsWayOn(label: MyGameLabel, onClick: () -> Unit) {
    MyGameWayOn(
        label = label,
        isBusy = false,
        busyDescription = chromeResource(R.string.lessons_waiting),
        onClick = onClick,
    )
}
