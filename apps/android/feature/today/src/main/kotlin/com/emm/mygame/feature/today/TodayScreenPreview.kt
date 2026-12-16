package com.emm.mygame.feature.today

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.PreviewMyGame
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.town.TownResourceKind
import com.emm.mygame.core.model.town.building.TownBuildingKind
import com.emm.mygame.core.model.town.hiring.TownHireKind
import com.emm.mygame.core.model.town.news.TownNews
import com.emm.mygame.core.projection.town.building.BlockReason
import com.emm.mygame.core.projection.town.building.CostLine
import com.emm.mygame.core.projection.town.building.NextLevelLine
import com.emm.mygame.core.projection.town.building.StartStatus
import com.emm.mygame.core.ui.ReadingSpan
import com.emm.mygame.core.ui.voice.OpenSentence
import com.emm.mygame.core.ui.voice.VoiceControlsState
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private val previewLesson: LessonId = LessonId("lesson-1")

private val previewAt: Instant = Instant.parse("2026-11-18T23:15:00Z")

private val previewWhatHappened: TodayUiState.WhatHappened = TodayUiState.WhatHappened(
    events = listOf(
        TodayUiState.NewsEvent.Achievement(TownNews.BuildingWorkFinished(previewAt, TownBuildingKind.Farm, level = 2)),
        TodayUiState.NewsEvent.Plain(TownNews.HiringDelivered(previewAt, TownHireKind.Worker, count = 3)),
    ),
    receivedAt = previewAt,
    close = TodayUiState.NewsClose.Idle,
)

private val previewNextLevel: NextLevelLine = NextLevelLine(
    level = 2,
    costs = listOf(CostLine(TownResourceKind.Money, amount = 50, isShort = false)),
    duration = 3.minutes,
    people = 1,
    wordsNeeded = null,
)

private val previewNavigation: TodayNavigation = TodayNavigation(
    onLessonOpen = {},
    onReviewsOpen = {},
    onNewsOpen = {},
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
            town = TodayUiState.TownRows(
                whatHappened = previewWhatHappened,
                work = null,
                canDo = listOf(TodayUiState.CanDo(TownBuildingKind.Farm, previewNextLevel)),
                locked = listOf(
                    TodayUiState.Locked(
                        building = TownBuildingKind.School,
                        next = previewNextLevel,
                        block = BlockReason.PeopleShort(needed = 5, free = 2),
                    ),
                ),
                build = StartStatus.Idle,
            ),
            keepGoing = null,
        ),
        TodayUiState.Content(
            eyebrow = TodayUiState.Eyebrow.WhatIsNext,
            first = TodayUiState.FirstCard.Reviews(count = 10, readFirst = previewLesson),
            start = TodayUiState.LessonStart.Idle,
            town = TodayUiState.TownRows(
                whatHappened = null,
                work = TodayUiState.RunningWork(TownBuildingKind.Farm, level = 2, remaining = 40.minutes, previewAt),
                canDo = emptyList(),
                locked = emptyList(),
                build = StartStatus.Idle,
            ),
            keepGoing = null,
        ),
        TodayUiState.Content(
            eyebrow = TodayUiState.Eyebrow.WhatIsNext,
            first = TodayUiState.FirstCard.CaughtUp(
                nextReview = TodayUiState.TimeAt(remaining = 3.hours, at = previewAt),
            ),
            start = TodayUiState.LessonStart.Idle,
            town = null,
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
