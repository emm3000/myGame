package com.emm.mygame.feature.learning.me

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.control.MyGameOutlinedDoor
import com.emm.mygame.core.designsystem.text.MyGameSectionTitle
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.text.formatQuantity
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.core.ui.fixedLabel
import com.emm.mygame.feature.learning.R
import com.emm.mygame.feature.learning.words.WordGroup

@Composable
internal fun YourWords(
    content: MeUiState.Content,
    onHomeOpen: () -> Unit,
    onListOpen: (WordGroup) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step3), modifier = modifier) {
        MyGameSectionTitle(label = chromeResource(R.string.me_words))
        if (content.counts.isEmpty()) {
            NoWordsYet(onHomeOpen = onHomeOpen)
        } else {
            content.counts.forEach { counted: MeUiState.WordCount -> WordCountDoor(counted, onListOpen) }
        }
    }
}

@Composable
private fun NoWordsYet(onHomeOpen: () -> Unit) {
    MyGameText(
        text = fixedCopyResource(R.string.me_empty),
        style = MyGameTypography.body,
        color = MyGameTheme.colors.inkMuted,
    )
    MyGameOutlinedDoor(label = chromeResource(R.string.review_go_home), onClick = onHomeOpen)
}

@Composable
private fun WordCountDoor(counted: MeUiState.WordCount, onListOpen: (WordGroup) -> Unit) {
    MyGameOutlinedDoor(
        label = chromeResource(counted.group.title, "count" to formatQuantity(counted.count.toLong())),
        caption = fixedLabel(fixedCopyResource(counted.group.line, "count" to counted.count)),
        onClick = { onListOpen(counted.group) },
    )
}

@get:StringRes
private val WordGroup.title: Int
    get() = when (this) {
        WordGroup.ToWorkOn -> R.string.me_to_work_on
        WordGroup.CanRead -> R.string.me_can_read
        WordGroup.CanName -> R.string.me_can_name
        WordGroup.Learned -> R.string.me_learned
    }

@get:StringRes
private val WordGroup.line: Int
    get() = when (this) {
        WordGroup.ToWorkOn -> R.string.me_to_work_on_line
        WordGroup.CanRead -> R.string.me_can_read_line
        WordGroup.CanName -> R.string.me_can_name_line
        WordGroup.Learned -> R.string.me_learned_line
    }
