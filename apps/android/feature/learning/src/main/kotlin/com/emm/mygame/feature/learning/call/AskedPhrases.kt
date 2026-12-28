package com.emm.mygame.feature.learning.call

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import com.emm.mygame.core.designsystem.art.MyGameIcon
import com.emm.mygame.core.designsystem.art.MyGameIcons
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.call.CallPhrase
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.feature.learning.R

@Composable
internal fun AskedPhrases(ongoing: CallUiState.Ongoing, modifier: Modifier = Modifier) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(MyGameSpacing.step4),
        verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step2),
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        ongoing.phrases.forEach { phrase: CallPhrase ->
            AskedPhrase(text = phrase.text, isSaid = phrase.word in ongoing.saidWords, style = MyGameTypography.label)
        }
    }
}

@Composable
internal fun AskedPhrase(text: String, isSaid: Boolean, style: TextStyle) {
    val spoken: String = fixedCopyResource(
        if (isSaid) R.string.call_phrase_said else R.string.call_phrase_not_yet,
        "phrase" to text,
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(MyGameSpacing.step1),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = spoken },
    ) {
        if (isSaid) MyGameIcon(icon = MyGameIcons.check, tint = MyGameTheme.colors.ink)
        MyGameText(
            text = englishTextOf(text),
            style = style,
            color = if (isSaid) MyGameTheme.colors.ink else MyGameTheme.colors.inkMuted,
        )
    }
}
