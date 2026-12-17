package com.emm.mygame.feature.lessons.words

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.control.MyGameOutlinedDoor

@Composable
internal fun WordActions(
    reading: LessonWordsUiState.Reading,
    onWayOn: (LessonWordsUiState.WayOn) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (reading.isLastWord) return
    MyGameOutlinedDoor(label = wayOnLabelOf(reading.wayOn), onClick = { onWayOn(reading.wayOn) }, modifier = modifier)
}
