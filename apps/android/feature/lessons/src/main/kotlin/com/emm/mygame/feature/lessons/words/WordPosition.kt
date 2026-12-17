package com.emm.mygame.feature.lessons.words

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.ui.PlayerCopy
import com.emm.mygame.core.ui.rememberPlayerCopy
import com.emm.mygame.feature.lessons.R
import com.emm.mygame.feature.lessons.keptCountLineOf

@Composable
internal fun WordPosition(reading: LessonWordsUiState.Reading, modifier: Modifier = Modifier) {
    val copy: PlayerCopy = rememberPlayerCopy()
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step1), modifier = modifier) {
        CountLine(
            label = copy.chrome(
                R.string.lessons_lesson_word_position,
                "number" to (reading.index + 1).toString(),
                "count" to reading.words.size.toString(),
            ),
        )
        if (reading.keptCount > 0) CountLine(label = copy.keptCountLineOf(reading.keptCount))
    }
}

@Composable
private fun CountLine(label: MyGameLabel, modifier: Modifier = Modifier) {
    MyGameText(
        label = label,
        style = MyGameTypography.caption,
        color = MyGameTheme.colors.inkMuted,
        modifier = modifier,
    )
}
