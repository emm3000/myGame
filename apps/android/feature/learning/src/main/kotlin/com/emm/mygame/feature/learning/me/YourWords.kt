package com.emm.mygame.feature.learning.me

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.control.MyGameOutlinedDoor
import com.emm.mygame.core.designsystem.frame.MyGameCard
import com.emm.mygame.core.designsystem.frame.MyGameHairline
import com.emm.mygame.core.designsystem.text.MyGameSectionTitle
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.text.formatQuantity
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.feature.learning.R

@Composable
internal fun YourWords(content: MeUiState.Content, onHomeOpen: () -> Unit, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step3), modifier = modifier) {
        MyGameSectionTitle(label = chromeResource(R.string.me_words))
        if (content.counts.isEmpty()) {
            NoWordsYet(onHomeOpen = onHomeOpen)
        } else {
            WordCounts(content = content)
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
private fun WordCounts(content: MeUiState.Content, modifier: Modifier = Modifier) {
    MyGameCard(modifier = modifier) {
        content.counts.forEachIndexed { index: Int, counted: MeUiState.WordCount ->
            if (index > 0) MyGameHairline()
            WordCountRow(counted = counted)
        }
    }
}

@Composable
private fun WordCountRow(counted: MeUiState.WordCount, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step1),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = MyGameSpacing.step3)
            .semantics(mergeDescendants = true) {},
    ) {
        MyGameText(
            label = chromeResource(counted.group.title, "count" to formatQuantity(counted.count.toLong())),
            style = MyGameTypography.heading,
            color = MyGameTheme.colors.ink,
        )
        MyGameText(
            text = fixedCopyResource(counted.group.line, "count" to counted.count),
            style = MyGameTypography.body,
            color = MyGameTheme.colors.inkMuted,
        )
    }
}

@get:StringRes
private val MeUiState.WordGroup.title: Int
    get() = when (this) {
        MeUiState.WordGroup.ToWorkOn -> R.string.me_to_work_on
        MeUiState.WordGroup.CanRead -> R.string.me_can_read
        MeUiState.WordGroup.CanName -> R.string.me_can_name
        MeUiState.WordGroup.Learned -> R.string.me_learned
    }

@get:StringRes
private val MeUiState.WordGroup.line: Int
    get() = when (this) {
        MeUiState.WordGroup.ToWorkOn -> R.string.me_to_work_on_line
        MeUiState.WordGroup.CanRead -> R.string.me_can_read_line
        MeUiState.WordGroup.CanName -> R.string.me_can_name_line
        MeUiState.WordGroup.Learned -> R.string.me_learned_line
    }
