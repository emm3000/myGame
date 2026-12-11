package com.emm.mygame.feature.school

import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.TestClock
import kotlin.time.Duration
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent

internal val readInstant: Instant = Instant.parse("2026-11-05T10:00:00Z")

internal val firstLesson: LessonId = LessonId("lesson-1")

internal val secondLesson: LessonId = LessonId("lesson-2")

internal fun learnerLessonOf(
    id: LessonId = firstLesson,
    isStudied: Boolean = false,
    wordCount: Int = 5,
    readings: List<LearnerSnapshot.WordReading> = emptyList(),
    standings: List<LearnerSnapshot.WordStanding> = List(size = wordCount) { LearnerSnapshot.WordStanding.NotStarted },
    theme: String = "A day at work",
): LearnerSnapshot.Lesson = LearnerSnapshot.Lesson(
    id = id,
    theme = theme,
    isStudied = isStudied,
    isRetained = false,
    wordCount = wordCount,
    enteringWordCount = wordCount,
    readings = readings,
    standings = standings,
)

internal fun learnerOf(
    lessons: List<LearnerSnapshot.Lesson> = listOf(learnerLessonOf()),
    texts: List<LearnerSnapshot.TextTitle> = emptyList(),
    hasBandStarted: Boolean = false,
    bandLines: List<LearnerSnapshot.BandLine> = emptyList(),
    nextStep: LearnerNextStep = LearnerNextStep.LessonToStudy(firstLesson, text = null),
    nextDueAt: Instant? = null,
    readAt: Instant = readInstant,
): LearnerSnapshot = LearnerSnapshot(
    lessons = lessons,
    texts = texts,
    hasBandStarted = hasBandStarted,
    bandLines = bandLines,
    retainedWords = null,
    stableWordCount = 0,
    retainedWordCount = 0,
    nextStep = nextStep,
    nextDueAt = nextDueAt,
    readAt = readAt,
)

internal fun schoolContentOf(read: LearnerSnapshot, now: Instant = readInstant): SchoolUiState.Content =
    read.contentAt(now = now, gap = Duration.ZERO, taps = SchoolTaps.none)

internal fun contentOf(viewModel: SchoolViewModel): SchoolUiState.Content =
    viewModel.state.value as SchoolUiState.Content

internal fun TestScope.schoolViewModelOf(
    learner: FakeLearnerRepository,
    start: Instant = readInstant,
): SchoolViewModel {
    val viewModel: SchoolViewModel = SchoolViewModel(learner, TestClock(testScheduler, start))
    backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) {
        try {
            awaitCancellation()
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }
    return viewModel
}

internal fun TestScope.schoolReadingFrom(learner: FakeLearnerRepository, read: LearnerSnapshot): SchoolViewModel {
    learner.answerRead(LearnerReadResult.Read(read))
    val viewModel: SchoolViewModel = schoolViewModelOf(learner)
    runCurrent()
    return viewModel
}
