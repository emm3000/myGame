package com.emm.mygame.feature.today

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.overview.LessonStartResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal class TodayLessonStart(
    private val learner: LearnerRepository,
    private val scope: CoroutineScope,
    private val onChange: () -> Unit,
    private val onStarted: (LessonId) -> Unit,
) {

    var status: TodayUiState.LessonStart = TodayUiState.LessonStart.Idle
        private set

    private var areWordsAwaited: Boolean = false

    fun study(lesson: LessonId) {
        if (status == TodayUiState.LessonStart.Starting) return
        status = TodayUiState.LessonStart.Starting
        areWordsAwaited = true
        onChange()
        scope.launch {
            val answer: LessonStartResult = learner.startLesson(lesson)
            status = when (answer) {
                is LessonStartResult.Started -> TodayUiState.LessonStart.Idle
                LessonStartResult.LessonNotFound -> TodayUiState.LessonStart.LessonNotFound
                LessonStartResult.LessonAlreadyStudied -> TodayUiState.LessonStart.LessonAlreadyStudied
                LessonStartResult.Unreachable -> TodayUiState.LessonStart.Unreachable
            }
            onChange()
            if (answer is LessonStartResult.Started && areWordsAwaited) onStarted(lesson)
        }
    }

    fun leave() {
        areWordsAwaited = false
    }

    fun forgetRefusal() {
        if (status != TodayUiState.LessonStart.Starting) status = TodayUiState.LessonStart.Idle
    }
}
