package com.emm.mygame.feature.lessons.words

import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.lessons.LessonReadingRepository
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.reads.failedReadRetry
import com.emm.mygame.core.model.learning.reads.gapOf
import com.emm.mygame.core.model.learning.reads.serverNow
import com.emm.mygame.core.model.learning.words.LearnerWordsRepository
import com.emm.mygame.core.ui.voice.VoiceControlsState
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

class LessonWordsReads(
    private val learner: LearnerRepository,
    private val readings: LessonReadingRepository,
    private val words: LearnerWordsRepository,
    private val clock: Clock,
) {

    private var gap: Duration? = null

    fun now(): Instant? = gap?.let { known: Duration -> serverNow(clock, known) }

    fun readsOf(
        visit: LessonVisit,
        voice: () -> VoiceControlsState,
        hasWordsAhead: () -> Boolean,
    ): Flow<LessonWordsRead> = flow {
        if (visit is LessonVisit.Study) return@flow emit(LessonWordsRead.Opened(firstPartOf(visit, voice())))
        val nextReadAt: Instant? = open(visit, voice)
        followDueWords(visit, voice, hasWordsAhead, firstReadAt = nextReadAt)
    }

    private suspend fun FlowCollector<LessonWordsRead>.open(
        visit: LessonVisit,
        voice: () -> VoiceControlsState,
    ): Instant? = coroutineScope {
        val learnerRead: Deferred<LearnerDueWords> = async { readDueWords() }
        val firstPart: LessonWordsUiState = firstPartOf(visit, voice())
        emit(LessonWordsRead.Opened(firstPart))
        if (firstPart !is LessonWordsUiState.Open) {
            learnerRead.cancel()
            return@coroutineScope null
        }
        val dueWords: LearnerDueWords = learnerRead.await()
        emit(LessonWordsRead.StillShown(firstPart.wordIds - dueWords.keptWords))
        dueWords.nextReadAt
    }

    private suspend fun FlowCollector<LessonWordsRead>.followDueWords(
        visit: LessonVisit,
        voice: () -> VoiceControlsState,
        hasWordsAhead: () -> Boolean,
        firstReadAt: Instant?,
    ) {
        var readAgainAt: Instant? = firstReadAt
        while (readAgainAt != null) {
            delay(readAgainAt - clock.now())
            if (!hasWordsAhead()) return
            val nextReadAt: Instant? = readDueWords().nextReadAt
            val stillShown: Set<WordId>? = firstPartOf(visit, voice()).shownWordIds()
            if (stillShown != null) emit(LessonWordsRead.StillShown(stillShown))
            readAgainAt = if (stillShown == null) retryBefore(nextReadAt) else nextReadAt
        }
    }

    private fun retryBefore(nextReadAt: Instant?): Instant =
        listOfNotNull(nextReadAt, clock.now() + failedReadRetry).min()

    private suspend fun readDueWords(): LearnerDueWords = when (val answer: LearnerReadResult = learner.read()) {
        is LearnerReadResult.Read -> dueWordsOf(answer.learner)
        LearnerReadResult.Unreachable ->
            LearnerDueWords(nextReadAt = clock.now() + failedReadRetry, keptWords = emptySet())
    }

    private fun dueWordsOf(read: LearnerSnapshot): LearnerDueWords = LearnerDueWords(
        nextReadAt = read.nextDueAt?.let { dueAt: Instant -> dueAt - gapOf(read.readAt, clock) },
        keptWords = read.keptWordIds(),
    )

    private suspend fun firstPartOf(visit: LessonVisit, voice: VoiceControlsState): LessonWordsUiState = when (visit) {
        is LessonVisit.Study -> firstPartToStudy(visit, voice)
        is LessonVisit.Again -> visit.firstPartOf(readings.readLesson(visit.lesson), voice)
        LessonVisit.Practice -> words.readWords().firstPartToPractice(voice)
        is LessonVisit.PracticeMissed -> visit.firstPartOf(words.readWords(), voice)
    }

    private suspend fun firstPartToStudy(study: LessonVisit.Study, voice: VoiceControlsState): LessonWordsUiState =
        when (val answer: LearnerReadResult = learner.read()) {
            is LearnerReadResult.Read -> {
                gap = gapOf(answer.learner.readAt, clock)
                answer.learner.firstPartOf(study.lesson, voice)
            }
            LearnerReadResult.Unreachable -> LessonWordsUiState.Failed
        }

    private data class LearnerDueWords(val nextReadAt: Instant?, val keptWords: Set<WordId>)
}
