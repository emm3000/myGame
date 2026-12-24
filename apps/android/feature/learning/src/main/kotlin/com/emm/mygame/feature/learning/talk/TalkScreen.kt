package com.emm.mygame.feature.learning.talk

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import com.emm.mygame.core.designsystem.navigation.MyGamePartsBar
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.isLargeType
import com.emm.mygame.core.model.learning.talk.TalkPlace
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.model.voice.KeptTalk
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.core.ui.voice.VoiceControlsState.Recorder
import com.emm.mygame.feature.learning.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import com.emm.mygame.core.ui.R as CoreUiR

@Composable
internal fun TalkScreen(state: TalkUiState, onIntent: (TalkIntent) -> Unit, modifier: Modifier = Modifier) {
    val taking: TalkUiState.Taking? = state as? TalkUiState.Taking
    val awake: Modifier = if (taking?.isRecording == true) Modifier.keepScreenOn() else Modifier
    val isTakeLineScrolled: Boolean = isLargeType()
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MyGameTheme.colors.surface)
            .safeDrawingPadding()
            .then(awake),
    ) {
        MyGamePartsBar(
            partCount = TalkPlace.entries.size,
            openPart = openPartOf(state),
            filled = filledOf(state),
            closeLabel = fixedCopyResource(CoreUiR.string.ui_lesson_close),
            onClose = { onIntent(TalkIntent.CloseTapped) },
            modifier = Modifier.padding(horizontal = MyGameSpacing.step4),
        )
        if (taking?.isAskingToLeave == true) {
            QuestionInPlace(
                question = R.string.talk_leave,
                yes = R.string.talk_leave_yes,
                no = R.string.talk_leave_no,
                onYes = { onIntent(TalkIntent.LeaveTapped) },
                onNo = { onIntent(TalkIntent.StayTapped) },
                modifier = Modifier.padding(horizontal = MyGameSpacing.step4),
            )
        }
        TalkStep(
            state = state,
            isTakeLineScrolled = isTakeLineScrolled,
            onIntent = onIntent,
            modifier = Modifier.weight(1f),
        )
        if (taking != null) {
            TakeControls(
                taking = taking,
                hasTakeLine = !isTakeLineScrolled,
                onIntent = onIntent,
                modifier = Modifier.padding(horizontal = MyGameSpacing.step5, vertical = MyGameSpacing.step4),
            )
        }
    }
}

@Composable
private fun TalkStep(
    state: TalkUiState,
    isTakeLineScrolled: Boolean,
    onIntent: (TalkIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll: ScrollState =
        rememberSaveable(
            (state as? TalkUiState.Taking)?.task,
            openPartOf(state),
            state is TalkUiState.Ended,
            saver = ScrollState.Saver,
        ) { ScrollState(initial = 0) }
    Column(
        verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step4),
        modifier = modifier
            .verticalScroll(scroll)
            .padding(horizontal = MyGameSpacing.step5, vertical = MyGameSpacing.step4),
    ) {
        when (state) {
            TalkUiState.Opening -> Unit
            is TalkUiState.Taking -> {
                if (isTakeLineScrolled) TakeLine(place = state.place)
                TalkPage(taking = state)
                if (state.isBeforeFirstTake) OtherTalks(taking = state, scroll = scroll, onIntent = onIntent)
            }
            is TalkUiState.Ended -> TalkEnd(ended = state, onIntent = onIntent)
        }
    }
}

@Composable
private fun OtherTalks(taking: TalkUiState.Taking, scroll: ScrollState, onIntent: (TalkIntent) -> Unit) {
    val scope: CoroutineScope = rememberCoroutineScope()
    taking.last?.let { last: KeptTalk ->
        LastTalkLink(last = last, onOpen = { onIntent(TalkIntent.LastTalkTapped) })
    }
    TaskChoice(
        taking = taking,
        onOpen = { onIntent(TalkIntent.SomethingElseTapped) },
        onPick = { task: TalkTask ->
            onIntent(TalkIntent.TaskTapped(task))
            scope.launch { scroll.scrollTo(0) }
        },
    )
}

private fun openPartOf(state: TalkUiState): Int = when (state) {
    TalkUiState.Opening -> 0
    is TalkUiState.Taking -> state.place.ordinal
    is TalkUiState.Ended -> TalkPlace.Last.ordinal
}

private fun filledOf(state: TalkUiState): Float = when (state) {
    TalkUiState.Opening -> 0f
    is TalkUiState.Taking -> {
        val recording: Recorder.Recording? = state.recorder as? Recorder.Recording
        if (recording == null) 0f else 1f - (recording.left / state.place.longest).toFloat()
    }
    is TalkUiState.Ended -> 1f
}
