package com.emm.mygame.feature.lessons

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.control.MyGameOutlinedDoor
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.text.MyGameSectionTitle
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.ui.chromeResource

@Composable
internal fun TextRows(
    content: LessonsUiState.Content,
    onTextOpen: (TextId) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (content.texts.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step1), modifier = modifier) {
        MyGameSectionTitle(label = chromeResource(R.string.lessons_texts))
        content.texts.forEach { card: LessonsUiState.TextCard ->
            MyGameOutlinedDoor(
                label = MyGameLabel(text = card.title, translation = null),
                labelLineOf = ::englishTextOf,
                onClick = { onTextOpen(card.text) },
            )
        }
    }
}
