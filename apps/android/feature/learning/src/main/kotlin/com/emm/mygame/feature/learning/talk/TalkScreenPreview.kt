package com.emm.mygame.feature.learning.talk

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.PreviewMyGame
import com.emm.mygame.core.model.learning.talk.TalkPlace
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.model.voice.KeptTalk
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import com.emm.mygame.core.ui.voice.VoiceControlsState.Recorder
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private val previewReady: TalkUiState.Taking = TalkUiState.Taking(
    task = TalkTask.DailyUpdate,
    keptLengths = emptyList(),
    recorder = Recorder.Ready,
    lost = null,
    isAskingToLeave = false,
    isPickingTask = false,
    last = null,
)

private val previewLast: KeptTalk =
    KeptTalk(Instant.parse("2026-12-24T15:00:00Z"), firstLength = 58.seconds, lastLength = 30.seconds)

private class TalkStates : PreviewParameterProvider<TalkUiState> {
    override val values: Sequence<TalkUiState> = sequenceOf(
        previewReady,
        previewReady.copy(isPickingTask = true),
        previewReady.copy(last = previewLast),
        previewReady.copy(recorder = Recorder.Recording(left = 42.seconds)),
        previewReady.copy(recorder = Recorder.Denied),
        previewReady.copy(keptLengths = listOf(58.seconds), lost = TalkUiState.LostTake.Cut, isAskingToLeave = true),
        previewReady.copy(keptLengths = listOf(58.seconds, 45.seconds), lost = TalkUiState.LostTake.TooShort),
        previewReady.copy(lost = TalkUiState.LostTake.MicrophoneBusy),
        previewReady.copy(lost = TalkUiState.LostTake.NoRoom),
        TalkUiState.Ended(
            task = TalkTask.DailyUpdate,
            firstLength = 58.seconds,
            lastLength = 30.seconds,
            asked = TalkPlace.First,
            isSounding = true,
            isAskingToDelete = false,
        ),
        TalkUiState.Ended(
            task = TalkTask.DailyUpdate,
            firstLength = previewLast.firstLength,
            lastLength = previewLast.lastLength,
            asked = null,
            isSounding = false,
            isAskingToDelete = true,
        ),
    )
}

@PreviewMyGame
@Composable
private fun TalkScreenPreview(@PreviewParameter(TalkStates::class) state: TalkUiState) {
    ProvideCopyLanguage(language = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Scaffold)) {
        MyGamePreviewSurface {
            TalkScreen(state = state, onIntent = {})
        }
    }
}
