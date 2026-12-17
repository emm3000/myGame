package com.emm.mygame.feature.lessons

import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.WordId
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
    topic: LearnerSnapshot.Topic? = LearnerSnapshot.Topic.DayToDay,
): LearnerSnapshot.Lesson = LearnerSnapshot.Lesson(
    id = id,
    theme = theme,
    topic = topic,
    isStudied = isStudied,
    isRetained = false,
    enteringWordCount = if (isStudied) 0 else wordCount,
    readings = readings,
    words = standings.mapIndexed { index: Int, standing: LearnerSnapshot.WordStanding ->
        LearnerSnapshot.Word(WordId("${id.value}-${index + 1}"), word = null, standing)
    },
)

internal fun learnerOf(
    lessons: List<LearnerSnapshot.Lesson> = listOf(learnerLessonOf()),
    texts: List<LearnerSnapshot.TextTitle> = emptyList(),
    nextStep: LearnerNextStep = LearnerNextStep.LessonToStudy(firstLesson, text = null),
    nextDueAt: Instant? = null,
    readAt: Instant = readInstant,
): LearnerSnapshot = LearnerSnapshot(
    lessons = lessons,
    texts = texts,
    retainedWords = null,
    stableWordCount = 0,
    retainedWordCount = 0,
    nextStep = nextStep,
    nextDueAt = nextDueAt,
    readAt = readAt,
)

internal fun lessonsContentOf(read: LearnerSnapshot, now: Instant = readInstant): LessonsUiState.Content =
    read.contentAt(now = now, gap = Duration.ZERO, taps = LessonsTaps.none)

internal fun contentOf(viewModel: LessonsViewModel): LessonsUiState.Content =
    viewModel.state.value as LessonsUiState.Content

internal fun lessonsOf(viewModel: LessonsViewModel): List<LessonId> = contentOf(viewModel).paths
    .flatMap(TopicPath::nodes)
    .filterIsInstance<PathNode.Lesson>()
    .map(PathNode.Lesson::lesson)

internal fun TestScope.lessonsViewModelOf(
    learner: FakeLearnerRepository,
    start: Instant = readInstant,
): LessonsViewModel {
    val viewModel: LessonsViewModel = LessonsViewModel(learner, TestClock(testScheduler, start))
    backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) {
        try {
            awaitCancellation()
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }
    return viewModel
}

internal fun TestScope.lessonsReadingFrom(learner: FakeLearnerRepository, read: LearnerSnapshot): LessonsViewModel {
    learner.answerRead(LearnerReadResult.Read(read))
    val viewModel: LessonsViewModel = lessonsViewModelOf(learner)
    runCurrent()
    return viewModel
}
