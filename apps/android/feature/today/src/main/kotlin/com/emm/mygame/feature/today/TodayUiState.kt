package com.emm.mygame.feature.today

import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.WordSupport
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
        val keepGoing: KeepGoing?,
    ) : TodayUiState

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

    data class TimeAt(val remaining: Duration, val at: Instant)

    sealed interface LessonStart {

        data object Idle : LessonStart

        data object Starting : LessonStart

        data object LessonNotFound : LessonStart

        data object LessonAlreadyStudied : LessonStart

        data object Unreachable : LessonStart
    }
}
