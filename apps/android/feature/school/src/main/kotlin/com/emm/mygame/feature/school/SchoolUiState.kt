package com.emm.mygame.feature.school

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import kotlin.time.Duration
import kotlin.time.Instant

sealed interface SchoolUiState {

    data object Loading : SchoolUiState

    data object Failed : SchoolUiState

    data class Content(
        val lessons: List<LessonCard>,
        val texts: List<TextCard>,
        val start: LessonRequestStatus,
        val isHoldoutNoteShown: Boolean,
        val bandLines: List<LearnerSnapshot.BandLine>,
        val reviews: ReviewsLine,
        val selected: LessonId? = null,
    ) : SchoolUiState {

        val shown: LessonCard?
            get() = lessons.featuredWith(selected)
    }

    data class TextCard(val text: TextId, val title: String)

    sealed interface ReviewsLine {

        data class Due(val count: Int, val readFirst: LessonId?) : ReviewsLine

        data class NoneDue(val nextReview: NextReview?) : ReviewsLine
    }

    data class NextReview(val remaining: Duration, val at: Instant)

    data class LessonCard(
        val lesson: LessonId,
        val number: Int,
        val theme: String,
        val wordCount: Int,
        val path: PathCounts,
        val isStudied: Boolean,
    )

    data class PathCounts(val held: Int, val read: Int, val reviewed: Int, val learned: Int)

    sealed interface LessonRequestStatus {

        data object Idle : LessonRequestStatus

        data object Waiting : LessonRequestStatus

        data class Refused(val lesson: LessonId, val refusal: StartRefusal) : LessonRequestStatus

        data class Unreachable(val lesson: LessonId) : LessonRequestStatus
    }

    enum class StartRefusal {
        LessonNotFound,
        LessonAlreadyStudied,
    }
}

internal fun List<SchoolUiState.LessonCard>.featuredWith(selected: LessonId?): SchoolUiState.LessonCard? {
    val unstudied: List<SchoolUiState.LessonCard> = filterNot(SchoolUiState.LessonCard::isStudied)
    val chosen: SchoolUiState.LessonCard? =
        unstudied.firstOrNull { card: SchoolUiState.LessonCard -> card.lesson == selected }
    return chosen ?: unstudied.firstOrNull()
}
