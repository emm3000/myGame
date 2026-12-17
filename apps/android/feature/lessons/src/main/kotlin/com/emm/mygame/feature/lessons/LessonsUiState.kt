package com.emm.mygame.feature.lessons

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.PathCounts
import kotlin.time.Duration
import kotlin.time.Instant

sealed interface LessonsUiState {

    data object Loading : LessonsUiState

    data object Failed : LessonsUiState

    data class Content(
        val lessons: List<LessonCard>,
        val texts: List<TextCard>,
        val start: LessonRequestStatus,
        val bandLines: List<LearnerSnapshot.BandLine>,
        val reviews: ReviewsLine,
        val selected: LessonId? = null,
    ) : LessonsUiState {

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

internal fun List<LessonsUiState.LessonCard>.featuredWith(selected: LessonId?): LessonsUiState.LessonCard? {
    val unstudied: List<LessonsUiState.LessonCard> = filterNot(LessonsUiState.LessonCard::isStudied)
    val chosen: LessonsUiState.LessonCard? =
        unstudied.firstOrNull { card: LessonsUiState.LessonCard -> card.lesson == selected }
    return chosen ?: unstudied.firstOrNull()
}
