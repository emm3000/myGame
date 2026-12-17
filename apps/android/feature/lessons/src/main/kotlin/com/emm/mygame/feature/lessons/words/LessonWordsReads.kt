package com.emm.mygame.feature.lessons.words

import com.emm.mygame.core.model.learning.lessons.LessonReadingRepository
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.reads.gapOf
import com.emm.mygame.core.model.learning.reads.serverNow
import com.emm.mygame.core.model.learning.words.LearnerWordsRepository
import com.emm.mygame.core.ui.voice.VoiceControlsState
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

    suspend fun firstPartOf(visit: LessonVisit, voice: VoiceControlsState): LessonWordsUiState = when (visit) {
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
