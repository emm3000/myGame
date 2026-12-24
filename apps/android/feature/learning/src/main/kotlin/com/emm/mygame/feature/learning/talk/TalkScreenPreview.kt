package com.emm.mygame.feature.learning.talk

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.PreviewMyGame
import com.emm.mygame.core.model.learning.talk.TalkPlace
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import com.emm.mygame.core.ui.voice.VoiceControlsState.Recorder
import kotlin.time.Duration.Companion.seconds

private val previewReady: TalkUiState.Taking = TalkUiState.Taking(
    task = TalkTask.DailyUpdate,
    keptLengths = emptyList(),
    recorder = Recorder.Ready,
    lost = null,
    isAskingToLeave = false,
    isPickingTask = false,
)

private class TalkStates : PreviewParameterProvider<TalkUiState> {
    override val values: Sequence<TalkUiState> = sequenceOf(
        previewReady,
        previewReady.copy(isPickingTask = true),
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
