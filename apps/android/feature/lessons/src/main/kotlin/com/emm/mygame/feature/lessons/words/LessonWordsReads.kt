package com.emm.mygame.feature.lessons.words

import com.emm.mygame.core.model.learning.lessons.LessonReadingRepository
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerRepository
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

    fun partsOf(visit: LessonVisit, voice: () -> VoiceControlsState): Flow<LessonWordsUiState> = flow {
        if (visit is LessonVisit.OfLesson) emit(firstPartOf(visit, voice())) else followPractice(visit, voice)
    }

    private suspend fun FlowCollector<LessonWordsUiState>.followPractice(
        visit: LessonVisit,
        voice: () -> VoiceControlsState,
    ): Unit = coroutineScope {
        val firstReadAgain: Deferred<Instant?> = async { nextReadOnPhone() }
        val first: LessonWordsUiState = firstPartOf(visit, voice())
        emit(first)
        if (first !is LessonWordsUiState.OutLoud) return@coroutineScope firstReadAgain.cancel()
        var readAgainAt: Instant? = firstReadAgain.await()
        while (readAgainAt != null) {
            delay(readAgainAt - clock.now())
            val nextReadAt: Instant? = nextReadOnPhone()
            val read: LessonWordsUiState = firstPartOf(visit, voice())
            emit(read)
            readAgainAt = if (read == LessonWordsUiState.Failed) retryBefore(nextReadAt) else nextReadAt
        }
    }

    private fun retryBefore(nextReadAt: Instant?): Instant =
        listOfNotNull(nextReadAt, clock.now() + failedReadRetry).min()

    private suspend fun nextReadOnPhone(): Instant? = when (val answer: LearnerReadResult = learner.read()) {
        is LearnerReadResult.Read ->
            answer.learner.nextDueAt?.let { dueAt: Instant -> dueAt - gapOf(answer.learner.readAt, clock) }
        LearnerReadResult.Unreachable -> clock.now() + failedReadRetry
    }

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
}
