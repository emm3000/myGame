package com.emm.mygame.feature.learning.call

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.control.MyGameButton
import com.emm.mygame.core.designsystem.frame.MyGameSunkenCard
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.call.CallPhrase
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.core.ui.fixedLabel
import com.emm.mygame.feature.learning.R

@Composable
internal fun CallEnd(ended: CallUiState.Ended, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val done: MyGameLabel = fixedLabel(R.string.call_end_done)
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step4), modifier = modifier) {
        MyGameText(
            text = fixedCopyResource(R.string.call_end_title, "count" to ended.saidWords.size.toString()),
            style = MyGameTypography.headline,
            color = MyGameTheme.colors.ink,
            modifier = Modifier.semantics { heading() },
        )
        MyGameSunkenCard {
            ended.phrases.forEach { phrase: CallPhrase ->
                AskedPhrase(
                    text = phrase.text,
                    isSaid = phrase.word in ended.saidWords,
                    style = MyGameTypography.title,
                )
            }
        }
        MyGameText(
            text = fixedCopyResource(R.string.call_end_line),
            style = MyGameTypography.body,
            color = MyGameTheme.colors.inkMuted,
        )
        MyGameButton(label = done, isBusy = false, busyDescription = done, onClick = onDone)
    }
}
