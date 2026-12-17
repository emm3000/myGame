package com.emm.mygame.feature.today

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.testing.FakeKeepGoingRepository
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.TestClock
import kotlin.time.Instant
import kotlinx.coroutines.test.TestScope

internal val readAt: Instant = Instant.parse("2026-11-05T10:00:00Z")

internal fun TestScope.todayViewModelOf(
    learner: FakeLearnerRepository,
    frames: FakeKeepGoingRepository,
    voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true),
    recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true),
): TodayViewModel = TodayViewModel(learner, frames, voice, recorder, TestClock(testScheduler, readAt))

internal fun newLearner(
    nextStep: LearnerNextStep = LearnerNextStep.CaughtUp(text = null),
    isFirstLessonStudied: Boolean = false,
    nextDueAt: Instant? = null,
    answeredAt: Instant = readAt,
): LearnerSnapshot = LearnerSnapshot(
    lessons = listOf(learnerLessonOf(LessonId("lesson-1"), isStudied = isFirstLessonStudied)),
    texts = emptyList(),
    bandLines = emptyList(),
    retainedWords = null,
    stableWordCount = 0,
    retainedWordCount = 0,
    nextStep = nextStep,
    nextDueAt = nextDueAt,
    readAt = answeredAt,
)

private fun learnerLessonOf(id: LessonId, isStudied: Boolean): LearnerSnapshot.Lesson = LearnerSnapshot.Lesson(
    id = id,
    theme = "A day at work",
    topic = LearnerSnapshot.Topic.DayToDay,
    isStudied = isStudied,
    isRetained = false,
    enteringWordCount = 5,
    readings = emptyList(),
    words = emptyList(),
)
