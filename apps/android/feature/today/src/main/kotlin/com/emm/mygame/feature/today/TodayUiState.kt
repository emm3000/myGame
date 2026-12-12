package com.emm.mygame.feature.today

import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.model.town.building.TownBuildingKind
import com.emm.mygame.core.model.town.news.TownNews
import com.emm.mygame.core.projection.town.building.BlockReason
import com.emm.mygame.core.projection.town.building.NextLevelLine
import com.emm.mygame.core.projection.town.building.StartStatus
import com.emm.mygame.core.ui.ReadingSpan
import com.emm.mygame.core.ui.supportOpenAt
import com.emm.mygame.core.ui.voice.OpenSentence
import kotlin.time.Duration
import kotlin.time.Instant

sealed interface TodayUiState {

    data object Loading : TodayUiState

    data object Failed : TodayUiState

    data class Content(
        val eyebrow: Eyebrow,
        val first: FirstCard,
        val start: LessonStart,
        val town: TownRows?,
        val keepGoing: KeepGoing?,
    ) : TodayUiState

    data class TownRows(
        val gained: List<TownSnapshot.Cost>,
        val whatHappened: WhatHappened?,
        val work: RunningWork?,
        val job: JobOut?,
        val canDo: List<CanDo>,
        val locked: List<Locked>,
        val build: StartStatus,
    )

    sealed interface KeepGoing {

        data class Text(val text: TextId, val title: String) : KeepGoing

        data class Frames(
            val sentences: List<List<FrameSpan>>,
            val readWordSpans: Set<ReadingSpan>,
            val tapped: ReadingSpan?,
            val open: OpenSentence?,
        ) : KeepGoing {

            val openIndex: Int?
                get() = open?.indexIn(sentences)

            val openSupport: WordSupport?
                get() = sentences.supportOpenAt(tapped)
        }
    }

    enum class Eyebrow { StartHere, WhatIsNext }

    sealed interface FirstCard {

        data class Study(val lesson: LessonId, val number: Int) : FirstCard

        data class Reviews(val count: Int, val readFirst: LessonId?) : FirstCard

        data class CaughtUp(val nextReview: TimeAt?) : FirstCard
    }

    data class WhatHappened(val events: List<NewsEvent>, val receivedAt: Instant, val close: NewsClose)

    sealed interface NewsEvent {

        val news: TownNews

        data class Achievement(override val news: TownNews) : NewsEvent

        data class Plain(override val news: TownNews) : NewsEvent
    }

    sealed interface NewsClose {

        data object Idle : NewsClose

        data object Waiting : NewsClose

        data object Unreachable : NewsClose
    }

    data class TimeAt(val remaining: Duration, val at: Instant)

    data class RunningWork(
        val building: TownBuildingKind,
        val level: Int,
        val remaining: Duration,
        val finishesAt: Instant,
    )

    data class CanDo(val building: TownBuildingKind, val next: NextLevelLine)

    data class Locked(val building: TownBuildingKind, val next: NextLevelLine, val block: BlockReason)

    data class JobOut(val phase: TownSnapshot.JobPhase, val remaining: Duration, val finishesAt: Instant)

    sealed interface LessonStart {

        data object Idle : LessonStart

        data object Starting : LessonStart

        data object LessonNotFound : LessonStart

        data object LessonAlreadyStudied : LessonStart

        data object Unreachable : LessonStart
    }
}
