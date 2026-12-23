package com.emm.mygame.feature.learning.reviews.sitting

import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import com.emm.mygame.feature.learning.words.LearnedWord
import kotlin.time.Duration
import kotlin.time.Instant

internal data class Sitting(
    val ratedCount: Int,
    private val words: Map<WordId, AnsweredWord>,
    private val opening: LearnerSnapshot?,
    private val offered: List<WordId>,
) {

    fun openedWith(read: LearnerSnapshot): Sitting = if (ratedCount == 0) copy(opening = read) else this

    fun answered(id: WordId, verdict: ReviewVerdict): Sitting = when (verdict) {
        ReviewVerdict.NearMiss, is ReviewVerdict.Comparison -> this
        is ReviewVerdict.Correct -> rated(id, with(verdict) { AnsweredWord(word, gloss, dueAt, isHadFirst = true) })
        is ReviewVerdict.Close -> rated(id, with(verdict) { AnsweredWord(word, gloss, dueAt, isHadFirst = true) })
        is ReviewVerdict.Wrong -> rated(id, with(verdict) { AnsweredWord(word, gloss, dueAt, isHadFirst = false) })
    }

    val missed: List<WordId>
        get() = words.filterValues { word: AnsweredWord -> !word.isHadFirst }.keys.toList()

    fun missedNotDueAt(now: Instant): List<WordId> =
        missed.filter { id: WordId -> words.getValue(id).dueAt > now }

    fun toPracticeAt(now: Instant, sent: EndAnswer<LearnerWords>): List<WordId> =
        missedNotDueAt(now).filter { id: WordId -> shownWordOf(id, sent) != null }

    fun offeringPracticeAt(now: Instant, sent: EndAnswer<LearnerWords>): Sitting =
        copy(offered = offeredDueAt(now) + toPracticeAt(now, sent))

    fun offeredDueAt(now: Instant): List<WordId> = offered - missedNotDueAt(now).toSet()

    fun nextMissedReturnIn(now: Instant): Duration? =
        missedNotDueAt(now).minOfOrNull { id: WordId -> words.getValue(id).dueAt - now }

    fun endAt(
        now: Instant,
        gap: Duration,
        sent: EndAnswer<LearnerWords>,
        after: EndAnswer<LearnerSnapshot>,
    ): ReviewUiState.SittingEnd? {
        if (words.isEmpty()) return null
        val notDue: List<WordId> = missedNotDueAt(now)
        return ReviewUiState.SittingEnd(
            firstTryCount = words.values.count(AnsweredWord::isHadFirst),
            answeredCount = words.size,
            missed = missed.map { id: WordId ->
                val shown: ReviewUiState.ShownWord? = shownWordOf(id, sent).takeIf { id in notDue }
                val isNamed: Boolean = id in notDue && (shown != null || sent !is EndAnswer.Arrived)
                words.getValue(id).missedAt(now, gap, id = id, shown = shown, isNamed = isNamed)
            },
            learned = learnedBy(after).map { id: WordId ->
                LearnedWord(words.getValue(id).word, sentence = shownWordOf(id, sent)?.sentence)
            },
        )
    }

    private fun learnedBy(after: EndAnswer<LearnerSnapshot>): List<WordId> {
        val retainedNow: Set<WordId> = (after as? EndAnswer.Arrived)?.read?.retainedWords() ?: return emptyList()
        val retainedBefore: Set<WordId> = opening?.retainedWords() ?: return emptyList()
        return words.keys.filter { id: WordId -> id in retainedNow && id !in retainedBefore }
    }

    private fun rated(id: WordId, latest: AnsweredWord): Sitting {
        val first: AnsweredWord = words[id] ?: latest
        return copy(
            ratedCount = ratedCount + 1,
            words = words + (id to latest.copy(isHadFirst = first.isHadFirst)),
        )
    }

    private fun AnsweredWord.missedAt(
        now: Instant,
        gap: Duration,
        id: WordId,
        shown: ReviewUiState.ShownWord?,
        isNamed: Boolean,
    ): ReviewUiState.MissedWord = ReviewUiState.MissedWord(
        id = id,
        word = word.takeIf { isNamed },
        gloss = gloss,
        shown = shown,
        remaining = dueAt - now,
        dueAt = dueAt - gap,
    )

    data class AnsweredWord(val word: String, val gloss: String, val dueAt: Instant, val isHadFirst: Boolean)

    companion object {
        fun openedOn(held: LearnerSnapshot?): Sitting =
            Sitting(ratedCount = 0, words = emptyMap(), opening = held, offered = emptyList())
    }
}

private fun LearnerSnapshot.retainedWords(): Set<WordId> = lessons
    .flatMap(LearnerSnapshot.Lesson::words)
    .filter { word: LearnerSnapshot.Word -> word.standing == LearnerSnapshot.WordStanding.Retained }
    .map(LearnerSnapshot.Word::id)
    .toSet()
