package com.emm.mygame.feature.lessons.words

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.feature.lessons.R

@Composable
internal fun WordPosition(reading: LessonWordsUiState.Reading, modifier: Modifier = Modifier) {
    MyGameText(
        label = chromeResource(
            R.string.lessons_lesson_word_position,
            "number" to (reading.index + 1).toString(),
            "count" to reading.words.size.toString(),
        ),
        style = MyGameTypography.caption,
        color = MyGameTheme.colors.inkMuted,
        modifier = modifier,
    )
}
