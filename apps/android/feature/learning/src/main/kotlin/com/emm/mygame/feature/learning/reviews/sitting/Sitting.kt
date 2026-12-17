package com.emm.mygame.feature.learning.reviews.sitting

import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import kotlin.time.Duration
import kotlin.time.Instant

internal data class Sitting(val ratedCount: Int, private val words: Map<WordId, AnsweredWord>) {

    fun answered(id: WordId, verdict: ReviewVerdict): Sitting = when (verdict) {
        ReviewVerdict.NearMiss, is ReviewVerdict.Comparison -> this
        is ReviewVerdict.Correct -> rated(id, with(verdict) { AnsweredWord(word, gloss, dueAt, isHadFirst = true) })
        is ReviewVerdict.Close -> rated(id, with(verdict) { AnsweredWord(word, gloss, dueAt, isHadFirst = true) })
        is ReviewVerdict.Wrong -> rated(id, with(verdict) { AnsweredWord(word, gloss, dueAt, isHadFirst = false) })
    }

    val missed: List<WordId>
        get() = words.filterValues { word: AnsweredWord -> !word.isHadFirst }.keys.toList()

    fun endAt(now: Instant, gap: Duration, sent: EndAnswer<LearnerWords>): ReviewUiState.SittingEnd? {
        if (words.isEmpty()) return null
        return ReviewUiState.SittingEnd(
            firstTryCount = words.values.count(AnsweredWord::isHadFirst),
            answeredCount = words.size,
            missed = missed.map { id: WordId ->
                words.getValue(id).missedAt(now, gap, id = id, shown = shownWordOf(id, sent))
            },
        )
    }

    private fun rated(id: WordId, latest: AnsweredWord): Sitting {
        val first: AnsweredWord = words[id] ?: latest
        return Sitting(
            ratedCount = ratedCount + 1,
            words = words + (id to latest.copy(isHadFirst = first.isHadFirst)),
        )
    }

    private fun AnsweredWord.missedAt(
        now: Instant,
        gap: Duration,
        id: WordId,
        shown: ReviewUiState.ShownWord?,
    ): ReviewUiState.MissedWord = ReviewUiState.MissedWord(
        id = id,
        word = word,
        gloss = gloss,
        shown = shown,
        remaining = dueAt - now,
        dueAt = dueAt - gap,
    )

    data class AnsweredWord(val word: String, val gloss: String, val dueAt: Instant, val isHadFirst: Boolean)

    companion object {
        val none: Sitting = Sitting(ratedCount = 0, words = emptyMap())
    }
}
