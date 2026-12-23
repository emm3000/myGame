package com.emm.mygame.feature.learning.tab

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import kotlin.time.Duration
import kotlin.time.Instant

sealed interface ReviewTabUiState {

    data object Loading : ReviewTabUiState

    data object Failed : ReviewTabUiState

    data class Content(val reviews: Reviews, val toWorkOn: ToWorkOn?, val texts: List<TextRow>) : ReviewTabUiState

    sealed interface Reviews {

        data class Due(val count: Int, val formats: List<FormatCount>, val readFirst: LessonId?) : Reviews

        data class NoneDue(val nextReview: NextReview?) : Reviews

        data object NoWords : Reviews
    }

    data class FormatCount(val format: Format, val count: Int)

    enum class Format {
        Heard,
        Typed,
        WholeSentence,
    }

    data class NextReview(val remaining: Duration, val at: Instant)

    sealed interface ToWorkOn {

        data object Reading : ToWorkOn

        data object Unreachable : ToWorkOn

        data class Listed(val words: List<MissedWord>, val keptCount: Int) : ToWorkOn
    }

    data class MissedWord(val word: String, val missedCount: Int, val reviewCount: Int)

    data class TextRow(val text: TextId, val title: String)
}
