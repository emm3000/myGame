package com.emm.mygame.feature.learning.talk

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.control.MyGameButton
import com.emm.mygame.core.designsystem.control.MyGameOutlinedButton
import com.emm.mygame.core.designsystem.control.MyGameTextLink
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.talk.TalkPlace
import com.emm.mygame.core.ui.durationLabelOf
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.core.ui.fixedLabel
import com.emm.mygame.core.ui.rememberPlayerCopy
import com.emm.mygame.core.ui.rememberRevealOnce
import com.emm.mygame.core.ui.voice.stoppableSound
import com.emm.mygame.feature.learning.R
import com.emm.mygame.feature.learning.learningDurationCopy
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

@Composable
internal fun TalkEnd(ended: TalkUiState.Ended, onIntent: (TalkIntent) -> Unit, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step4), modifier = modifier) {
        MyGameText(
            text = fixedCopyResource(R.string.talk_end_title),
            style = MyGameTypography.headline,
            color = MyGameTheme.colors.ink,
            modifier = Modifier.semantics { heading() },
        )
        MyGameText(
            text = fixedCopyResource(R.string.talk_end_question),
            style = MyGameTypography.gloss,
            color = MyGameTheme.colors.ink,
        )
        PlayButton(
            line = R.string.talk_end_play_first,
            length = ended.firstLength,
            isSounding = ended.sounding == TalkPlace.First,
            onClick = { onIntent(TalkIntent.PlayTapped(TalkPlace.First)) },
        )
        PlayButton(
            line = R.string.talk_end_play_last,
            length = ended.lastLength,
            isSounding = ended.sounding == TalkPlace.Last,
            onClick = { onIntent(TalkIntent.PlayTapped(TalkPlace.Last)) },
        )
        MyGameText(
            text = fixedCopyResource(R.string.talk_end_line),
            style = MyGameTypography.body,
            color = MyGameTheme.colors.inkMuted,
        )
        MyGameText(
            text = fixedCopyResource(R.string.talk_end_kept),
            style = MyGameTypography.body,
            color = MyGameTheme.colors.inkMuted,
        )
        val done: MyGameLabel = fixedLabel(R.string.talk_end_done)
        MyGameButton(
            label = done,
            isBusy = false,
            busyDescription = done,
            onClick = { onIntent(TalkIntent.DoneTapped) },
        )
        Deletion(isAsking = ended.isAskingToDelete, onIntent = onIntent)
    }
}

@Composable
private fun Deletion(isAsking: Boolean, onIntent: (TalkIntent) -> Unit) {
    if (!isAsking) {
        MyGameTextLink(
            label = fixedCopyResource(R.string.talk_end_delete),
            onClick = { onIntent(TalkIntent.DeleteTapped) },
        )
        return
    }
    QuestionInPlace(
        question = R.string.talk_delete_confirm,
        yes = R.string.talk_delete_yes,
        no = R.string.talk_delete_no,
        onYes = { onIntent(TalkIntent.DeleteConfirmed) },
        onNo = { onIntent(TalkIntent.KeepTapped) },
        modifier = Modifier.bringIntoViewRequester(rememberRevealOnce(Unit)),
    )
}

@Composable
private fun PlayButton(@StringRes line: Int, length: Duration, isSounding: Boolean, onClick: () -> Unit) {
    val wholeSeconds: Duration = length.inWholeSeconds.seconds
    val label: MyGameLabel = fixedLabel(
        rememberPlayerCopy().fixedCopy { text(line, "length" to durationLabelOf(wholeSeconds, learningDurationCopy)) },
    )
    MyGameOutlinedButton(
        label = label,
        isBusy = false,
        busyDescription = label,
        onClick = onClick,
        sound = stoppableSound(isSounding = isSounding),
    )
}
