package com.emm.mygame.feature.today

import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.numberOf
import com.emm.mygame.core.projection.countdownTo
import kotlin.time.Duration
import kotlin.time.Instant

internal fun LearnerSnapshot.todayAt(
    now: Instant,
    gap: Duration,
    start: TodayUiState.LessonStart,
    town: TodayUiState.TownRows?,
    keepGoing: TodayUiState.KeepGoing?,
): TodayUiState.Content = TodayUiState.Content(
    eyebrow = if (hasStudiedALesson()) TodayUiState.Eyebrow.WhatIsNext else TodayUiState.Eyebrow.StartHere,
    first = firstCardAt(now, gap),
    start = start,
    town = town,
    keepGoing = keepGoing,
)

private fun LearnerSnapshot.hasStudiedALesson(): Boolean = lessons.any(LearnerSnapshot.Lesson::isStudied)

private fun LearnerSnapshot.firstCardAt(now: Instant, gap: Duration): TodayUiState.FirstCard =
    when (val step: LearnerNextStep = nextStep) {
        is LearnerNextStep.LessonToStudy -> TodayUiState.FirstCard.Study(step.lesson, numberOf(step.lesson))
        is LearnerNextStep.Reviews -> TodayUiState.FirstCard.Reviews(step.count, step.readFirst.firstOrNull())
        is LearnerNextStep.CaughtUp -> TodayUiState.FirstCard.CaughtUp(
            nextReview = nextDueAt?.let { dueAt: Instant -> timeAt(dueAt, now, gap) },
        )
    }

private fun timeAt(at: Instant, now: Instant, gap: Duration): TodayUiState.TimeAt =
    TodayUiState.TimeAt(remaining = countdownTo(finishesAt = at, now = now), at = at - gap)
