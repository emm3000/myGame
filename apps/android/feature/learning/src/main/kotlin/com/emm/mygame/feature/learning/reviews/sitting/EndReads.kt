package com.emm.mygame.feature.learning.reviews.sitting

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.overview.LessonStartResult
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.core.model.learning.words.LearnerWordsRepository
import com.emm.mygame.core.model.learning.words.LearnerWordsResult
import com.emm.mygame.feature.learning.reviews.ReviewEffect
import com.emm.mygame.feature.learning.reviews.ReviewServerView
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import com.emm.mygame.feature.learning.reviews.readTriedTwice
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

internal class EndReads(
    private val learner: LearnerRepository,
    private val words: LearnerWordsRepository,
    private val scope: CoroutineScope,
    private val now: () -> Instant,
    private val onAnswer: ((ReviewServerView) -> ReviewServerView) -> Unit,
) {

    private val _effects: Channel<ReviewEffect> = Channel(Channel.BUFFERED)

    val effects: Flow<ReviewEffect> = _effects.receiveAsFlow()

    private var learnerReading: Job? = null

    private var wordsReading: Job? = null

    private var lessonStarting: Job? = null

    fun newSitting(): Sitting {
        lessonStarting?.cancel()
        return Sitting.openedOn(learner.learner.value)
    }

    fun readLearner() {
        learnerReading?.cancel()
        onAnswer(ReviewServerView::readingLearner)
        learnerReading = scope.launch {
            learner.readTriedTwice().collect { answer: LearnerReadResult ->
                onAnswer { server: ReviewServerView -> server.learnerRead(answer) }
            }
        }
    }

    fun readWordsAfter(sitting: Sitting) {
        if (sitting.ratedCount == 0) return
        stopWords()
        wordsReading = scope.launch {
            returnsOf(sitting).collectLatest {
                redraw()
                readWords()
            }
        }
    }

    fun stopWords() {
        wordsReading?.cancel()
    }

    fun startLesson(lesson: LessonId) {
        draw(ReviewUiState.LessonStart.Waiting)
        lessonStarting = scope.launch {
            val answer: LessonStartResult = learner.startLesson(lesson)
            draw(answer.toLessonStart())
            if (answer is LessonStartResult.Started) _effects.send(ReviewEffect.LessonStarted(lesson))
        }
    }

    private fun returnsOf(sitting: Sitting): Flow<Unit> = flow {
        emit(Unit)
        while (true) {
            delay(sitting.nextMissedReturnIn(now()) ?: return@flow)
            emit(Unit)
        }
    }

    private fun redraw() {
        onAnswer { server: ReviewServerView -> server }
    }

    private suspend fun readWords() {
        val answer: EndAnswer<LearnerWords> = words.readWords().toEndAnswer()
        onAnswer { server: ReviewServerView -> server.wordsRead(answer, now()) }
    }

    private fun draw(start: ReviewUiState.LessonStart) {
        onAnswer { server: ReviewServerView -> server.copy(lessonStart = start) }
    }
}

private fun LessonStartResult.toLessonStart(): ReviewUiState.LessonStart = when (this) {
    is LessonStartResult.Started -> ReviewUiState.LessonStart.Waiting
    LessonStartResult.LessonNotFound -> ReviewUiState.LessonStart.LessonNotFound
    LessonStartResult.LessonAlreadyStudied -> ReviewUiState.LessonStart.LessonAlreadyStudied
    LessonStartResult.Unreachable -> ReviewUiState.LessonStart.Unreachable
}

private fun LearnerWordsResult.toEndAnswer(): EndAnswer<LearnerWords> = when (this) {
    is LearnerWordsResult.Read -> EndAnswer.Arrived(words)
    LearnerWordsResult.Unreachable -> EndAnswer.Lost
}
