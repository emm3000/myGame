package com.emm.mygame.feature.today

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.PreviewMyGame
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.ui.ReadingSpan
import com.emm.mygame.core.ui.voice.OpenSentence
import com.emm.mygame.core.ui.voice.VoiceControlsState
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

private val previewLesson: LessonId = LessonId("lesson-1")

private val previewAt: Instant = Instant.parse("2026-11-18T23:15:00Z")

private val previewNavigation: TodayNavigation = TodayNavigation(
    onLessonOpen = {},
    onReviewsOpen = {},
    onTextOpen = {},
    onRecordSettingsOpen = {},
)

private val previewOpenSentence: OpenSentence = OpenSentence(
    text = "I live by the river.",
    voice = VoiceControlsState(
        canListen = true,
        recorder = VoiceControlsState.Recorder.Ready,
        hasTake = true,
        sounding = null,
    ),
)

private class TodayStates : PreviewParameterProvider<TodayUiState> {
    override val values: Sequence<TodayUiState> = sequenceOf(
        TodayUiState.Loading,
        TodayUiState.Failed,
        TodayUiState.Content(
            eyebrow = TodayUiState.Eyebrow.StartHere,
            first = TodayUiState.FirstCard.Study(previewLesson, number = 1),
            start = TodayUiState.LessonStart.Idle,
            keepGoing = null,
        ),
        TodayUiState.Content(
            eyebrow = TodayUiState.Eyebrow.WhatIsNext,
            first = TodayUiState.FirstCard.Reviews(count = 10, readFirst = previewLesson),
            start = TodayUiState.LessonStart.Idle,
            keepGoing = null,
        ),
        TodayUiState.Content(
            eyebrow = TodayUiState.Eyebrow.WhatIsNext,
            first = TodayUiState.FirstCard.CaughtUp(
                nextReview = TodayUiState.TimeAt(remaining = 3.hours, at = previewAt),
            ),
            start = TodayUiState.LessonStart.Idle,
            keepGoing = TodayUiState.KeepGoing.Frames(
                sentences = listOf(previewFrame),
                readWordSpans = setOf(ReadingSpan(sentence = 0, span = 1)),
                tapped = null,
                open = previewOpenSentence,
            ),
        ),
    )
}

@PreviewMyGame
@Composable
private fun TodayScreenPreview(@PreviewParameter(TodayStates::class) state: TodayUiState) {
    MyGamePreviewSurface {
        TodayScreen(state = state, onIntent = {}, navigation = previewNavigation)
    }
}

private val previewFrame: List<FrameSpan> = listOf(
    FrameSpan(text = "I live by the ", support = null),
    FrameSpan(text = "river", support = WordSupport(WordSupport.Shown.Beside, "río", WordSupport.Language.Spanish)),
    FrameSpan(text = ".", support = null),
)
